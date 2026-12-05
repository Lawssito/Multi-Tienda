package com.bexai.stockmulti.dto.usuario;

import com.bexai.stockmulti.model.usuario.Usuario;
import java.time.Duration;
import java.time.LocalDateTime;

/**
 * Solicitud de recuperación de contraseña que ve el administrador:
 * el código que debe entregarle al usuario y cuántos segundos le quedan.
 * GET /api/usuarios/recuperaciones
 */
public record RecuperacionDto(
        Long id,
        String nombre,
        String email,
        String codigo,
        long segundosRestantes
) {
    public static RecuperacionDto from(Usuario u, LocalDateTime ahora) {
        long segundos = Math.max(0, Duration.between(ahora, u.getCodigoExpira()).getSeconds());
        return new RecuperacionDto(u.getId(), u.getNombre(), u.getEmail(), u.getCodigoRecuperacion(), segundos);
    }
}
