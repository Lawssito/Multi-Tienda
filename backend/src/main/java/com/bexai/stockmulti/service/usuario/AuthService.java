package com.bexai.stockmulti.service.usuario;

import com.bexai.stockmulti.config.BeansConfig;
import com.bexai.stockmulti.dto.comun.MensajeResponse;
import com.bexai.stockmulti.dto.usuario.LoginRequest;
import com.bexai.stockmulti.dto.usuario.LoginResponse;
import com.bexai.stockmulti.dto.usuario.RegistroRequest;
import com.bexai.stockmulti.dto.usuario.RestablecerPasswordRequest;
import com.bexai.stockmulti.dto.usuario.UsuarioDto;
import com.bexai.stockmulti.model.usuario.Rol;
import com.bexai.stockmulti.model.usuario.Usuario;
import com.bexai.stockmulti.repository.usuario.UsuarioRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

import java.security.SecureRandom;
import java.time.LocalDateTime;

/**
 * SERVICE de autenticación: login, registro y recuperación de contraseña.
 * Son las operaciones que se pueden hacer SIN token (aún no hay sesión).
 */
@Service
@RequiredArgsConstructor
public class AuthService {

    private static final int MINUTOS_VALIDEZ_CODIGO = 15;

    private final UsuarioRepository usuarioRepository;
    private final PasswordEncoder passwordEncoder;   // BCrypt, definido en config/BeansConfig
    private final JwtService jwtService;
    private final SecureRandom random = new SecureRandom();

    public LoginResponse login(LoginRequest req) {
        // Mismo mensaje si el correo no existe o la clave está mal: no revela qué correos existen
        Usuario usuario = usuarioRepository.findByEmailIgnoreCase(req.email().trim())
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.UNAUTHORIZED, "Correo o contraseña incorrectos"));

        // matches() compara la clave escrita con el hash guardado
        if (!passwordEncoder.matches(req.password(), usuario.getPasswordHash())) {
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Correo o contraseña incorrectos");
        }
        if (!usuario.isAprobado()) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN,
                    "Tu cuenta está pendiente de aprobación por un administrador");
        }
        if (!usuario.isActivo()) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN,
                    "Tu cuenta está desactivada. Contacta al administrador");
        }
        return new LoginResponse(jwtService.generar(usuario), UsuarioDto.from(usuario));
    }

    public UsuarioDto registrar(RegistroRequest req) {
        String email = req.email().trim().toLowerCase();
        if (usuarioRepository.existsByEmailIgnoreCase(email)) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Ya existe una cuenta con ese correo");
        }
        Usuario usuario = new Usuario();
        usuario.setNombre(req.nombre().trim());
        usuario.setEmail(email);
        usuario.setTelefono(req.telefono());
        usuario.setPasswordHash(passwordEncoder.encode(req.password()));
        usuario.setRol(Rol.OPERADOR);   // rol por defecto; el administrador lo puede cambiar
        usuario.setAprobado(false);     // queda pendiente hasta que un administrador la apruebe
        usuario.setActivo(false);
        return UsuarioDto.from(usuarioRepository.save(usuario));
    }

    /**
     * Genera un código de 6 dígitos válido por 15 minutos.
     * El código NO se devuelve aquí: si se devolviera, cualquiera que conozca un correo podría
     * cambiar esa contraseña. Lo ve el administrador (GET /api/usuarios/recuperaciones) y se lo entrega.
     */
    public MensajeResponse solicitarCodigo(String email) {
        Usuario usuario = usuarioRepository.findByEmailIgnoreCase(email.trim())
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND, "No existe una cuenta con ese correo"));

        String codigo = String.format("%06d", random.nextInt(1_000_000));
        usuario.setCodigoRecuperacion(codigo);
        usuario.setCodigoExpira(LocalDateTime.now().plusMinutes(MINUTOS_VALIDEZ_CODIGO));
        usuarioRepository.save(usuario);

        return MensajeResponse.of("Código generado. Pídelo al administrador, vence en "
                + MINUTOS_VALIDEZ_CODIGO + " minutos");
    }

    public MensajeResponse restablecer(RestablecerPasswordRequest req) {
        Usuario usuario = usuarioRepository.findByEmailIgnoreCase(req.email().trim())
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND, "No existe una cuenta con ese correo"));

        boolean codigoValido = req.codigo().equals(usuario.getCodigoRecuperacion())
                && usuario.getCodigoExpira() != null
                && usuario.getCodigoExpira().isAfter(LocalDateTime.now());
        if (!codigoValido) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "El código es incorrecto o ya venció");
        }

        usuario.setPasswordHash(passwordEncoder.encode(req.nuevaPassword()));
        usuario.setCodigoRecuperacion(null);   // el código se usa una sola vez
        usuario.setCodigoExpira(null);
        usuarioRepository.save(usuario);
        return MensajeResponse.of("Contraseña actualizada. Ya puedes iniciar sesión");
    }
}
