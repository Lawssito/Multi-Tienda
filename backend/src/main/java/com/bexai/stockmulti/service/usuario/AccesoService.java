package com.bexai.stockmulti.service.usuario;

import com.bexai.stockmulti.model.usuario.Rol;
import com.bexai.stockmulti.model.usuario.Usuario;
import com.bexai.stockmulti.repository.usuario.UsuarioRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

/**
 * Reglas de acceso por sucursal: el ENCARGADO solo puede operar sobre SU sucursal.
 * Operador, gerencia y administrador pueden trabajar en cualquiera.
 */
@Service
@RequiredArgsConstructor
public class AccesoService {

    private final UsuarioRepository usuarioRepository;

    public Usuario usuario(Long id) {
        return usuarioRepository.findById(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Usuario no encontrado"));
    }

    public void verificarSucursal(Long usuarioId, Rol rol, Long sucursalId) {
        if (rol != Rol.ENCARGADO) {
            return;
        }
        Usuario u = usuario(usuarioId);
        if (u.getSucursal() == null || !u.getSucursal().getId().equals(sucursalId)) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Solo puedes operar en tu sucursal");
        }
    }
}
