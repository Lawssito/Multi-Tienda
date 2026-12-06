package com.bexai.stockmulti.service.usuario;

import com.bexai.stockmulti.dto.usuario.AsignarRolRequest;
import com.bexai.stockmulti.dto.usuario.CambiarPasswordRequest;
import com.bexai.stockmulti.dto.usuario.PerfilRequest;
import com.bexai.stockmulti.dto.usuario.RecuperacionDto;
import com.bexai.stockmulti.dto.usuario.UsuarioDto;
import com.bexai.stockmulti.model.sucursal.Sucursal;
import com.bexai.stockmulti.model.usuario.Rol;
import com.bexai.stockmulti.model.usuario.Usuario;
import com.bexai.stockmulti.repository.usuario.UsuarioRepository;
import com.bexai.stockmulti.service.sucursal.SucursalService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

import java.time.LocalDateTime;
import java.util.List;

/** SERVICE de usuarios: perfil propio y administración de cuentas. */
@Service
@RequiredArgsConstructor
public class UsuarioService {

    private final UsuarioRepository usuarioRepository;
    private final SucursalService sucursalService;
    private final PasswordEncoder passwordEncoder;

    public Usuario buscar(Long id) {
        return usuarioRepository.findById(id)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND, "Usuario " + id + " no encontrado"));
    }

    // ---------- Perfil propio (cualquier rol) ----------

    public UsuarioDto miPerfil(Long usuarioId) {
        return UsuarioDto.from(buscar(usuarioId));
    }

    public UsuarioDto actualizarPerfil(Long usuarioId, PerfilRequest req) {
        Usuario usuario = buscar(usuarioId);
        usuario.setNombre(req.nombre().trim());
        usuario.setTelefono(req.telefono());
        return UsuarioDto.from(usuarioRepository.save(usuario));
    }

    public void cambiarPassword(Long usuarioId, CambiarPasswordRequest req) {
        Usuario usuario = buscar(usuarioId);
        if (!passwordEncoder.matches(req.actual(), usuario.getPasswordHash())) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "La contraseña actual no es correcta");
        }
        usuario.setPasswordHash(passwordEncoder.encode(req.nueva()));
        usuarioRepository.save(usuario);
    }

    // ---------- Administración (solo ADMINISTRADOR) ----------

    public List<UsuarioDto> listar(boolean soloPendientes) {
        List<Usuario> usuarios = soloPendientes
                ? usuarioRepository.findByAprobadoFalse()
                : usuarioRepository.findAll();
        return usuarios.stream().map(UsuarioDto::from).toList();
    }

    /** Aprueba una cuenta o cambia su rol/sucursal/estado. */
    public UsuarioDto asignarAcceso(Long id, AsignarRolRequest req) {
        Usuario usuario = buscar(id);

        Sucursal sucursal = null;
        if (req.sucursalId() != null) {
            sucursal = sucursalService.buscar(req.sucursalId());   // 404 si no existe
        }
        // Regla de negocio: el encargado trabaja en UNA sucursal fija
        if (req.rol() == Rol.ENCARGADO && sucursal == null) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                    "Un encargado debe tener una sucursal asignada");
        }
        // El operador elige sucursal al entrar y gerencia ve todas: no llevan sucursal fija
        if (req.rol() != Rol.ENCARGADO) {
            sucursal = null;
        }

        usuario.setRol(req.rol());
        usuario.setSucursal(sucursal);
        usuario.setAprobado(true);      // al guardar el acceso la cuenta deja de estar pendiente
        usuario.setActivo(req.activo());
        return UsuarioDto.from(usuarioRepository.save(usuario));
    }

    /** Solicitudes de recuperación con código vigente, para que el administrador entregue el código. */
    public List<RecuperacionDto> recuperaciones() {
        LocalDateTime ahora = LocalDateTime.now();
        return usuarioRepository.findByCodigoRecuperacionIsNotNullAndCodigoExpiraAfter(ahora).stream()
                .map(u -> RecuperacionDto.from(u, ahora))
                .toList();
    }

    public void eliminar(Long id, Long usuarioActualId) {
        if (id.equals(usuarioActualId)) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "No puedes eliminar tu propia cuenta");
        }
        usuarioRepository.delete(buscar(id));
    }
}
