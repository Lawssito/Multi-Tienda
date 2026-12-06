package com.bexai.stockmulti.dto.inventario;

import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

/** Corregir la cantidad de un movimiento ya registrado (hoja "Cambiar cantidad"). */
public record CantidadRequest(
        @NotNull(message = "La cantidad es obligatoria")
        @Min(value = 0, message = "La cantidad no puede ser negativa")
        Integer cantidad,

        @Size(max = 120, message = "El motivo no puede superar 120 caracteres")
        String motivo
) {}
