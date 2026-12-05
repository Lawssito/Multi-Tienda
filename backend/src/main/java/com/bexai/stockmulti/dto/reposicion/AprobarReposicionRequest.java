package com.bexai.stockmulti.dto.reposicion;

import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

/** Gerencia aprueba: se crea un despacho con esta cantidad y proveedor. */
public record AprobarReposicionRequest(
        @NotNull(message = "La cantidad es obligatoria")
        @Min(value = 1, message = "La cantidad debe ser al menos 1") Integer cantidad,
        @Size(max = 80, message = "El proveedor no puede superar 80 caracteres") String proveedor
) {}
