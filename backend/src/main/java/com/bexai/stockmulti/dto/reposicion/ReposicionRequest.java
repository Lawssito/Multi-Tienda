package com.bexai.stockmulti.dto.reposicion;

import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

/** El encargado declara una reposición para su sucursal. */
public record ReposicionRequest(
        @NotNull(message = "La sucursal es obligatoria") Long sucursalId,
        @NotNull(message = "El producto es obligatorio") Long productoId,
        @NotNull(message = "La cantidad es obligatoria")
        @Min(value = 1, message = "La cantidad debe ser al menos 1") Integer cantidad,
        boolean urgente,
        @Size(max = 200, message = "La nota no puede superar 200 caracteres") String nota
) {}
