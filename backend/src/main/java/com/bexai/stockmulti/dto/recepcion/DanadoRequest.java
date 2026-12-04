package com.bexai.stockmulti.dto.recepcion;

import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

/** Marcar unidades dañadas de una línea. Con cantidad > 0 el motivo es obligatorio. */
public record DanadoRequest(
        @NotNull(message = "La cantidad es obligatoria")
        @Min(value = 0, message = "La cantidad no puede ser negativa") Integer cantidad,
        @Size(max = 30, message = "El motivo no puede superar 30 caracteres") String motivo,
        @Size(max = 150, message = "La nota no puede superar 150 caracteres") String nota
) {}
