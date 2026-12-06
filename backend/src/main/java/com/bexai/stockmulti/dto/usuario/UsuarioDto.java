package com.bexai.stockmulti.dto.usuario;

import com.bexai.stockmulti.model.usuario.Rol;
import com.bexai.stockmulti.model.usuario.Usuario;

/**
 * Datos públicos de un usuario. Se usa en vez de devolver la entidad para NO exponer
 * el hash de la contraseña ni el código de recuperación.
 */
public record UsuarioDto(
        Long id,
        String nombre,
        String email,
        String telefono,
        Rol rol,
        boolean aprobado,
        boolean activo,
        Long sucursalId,
        String sucursalNombre
) {
    public static UsuarioDto from(Usuario u) {
        return new UsuarioDto(
                u.getId(),
                u.getNombre(),
                u.getEmail(),
                u.getTelefono(),
                u.getRol(),
                u.isAprobado(),
                u.isActivo(),
                u.getSucursal() != null ? u.getSucursal().getId() : null,
                u.getSucursal() != null ? u.getSucursal().getNombre() : null
        );
    }
}
