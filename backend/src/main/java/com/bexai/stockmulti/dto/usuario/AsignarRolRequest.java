package com.bexai.stockmulti.dto.usuario;

import com.bexai.stockmulti.model.usuario.Rol;
import jakarta.validation.constraints.NotNull;

/**
 * El administrador aprueba o edita una cuenta: rol, sucursal (obligatoria para ENCARGADO)
 * y si está activa. PUT /api/usuarios/{id}/acceso
 */
public record AsignarRolRequest(
        @NotNull(message = "El rol es obligatorio")
        Rol rol,

        Long sucursalId,

        @NotNull(message = "Indica si la cuenta queda activa")
        Boolean activo
) {}
