package com.bexai.stockmulti.dto.recepcion;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

/** Empezar (o retomar) la recepción de una caja leyendo su código QR. */
public record IniciarRecepcionRequest(
        @NotBlank(message = "El código del despacho es obligatorio") String codigoDespacho,
        @NotNull(message = "La sucursal es obligatoria") Long sucursalId
) {}
