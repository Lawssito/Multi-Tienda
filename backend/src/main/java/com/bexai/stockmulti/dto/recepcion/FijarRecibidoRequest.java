package com.bexai.stockmulti.dto.recepcion;

import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;

public record FijarRecibidoRequest(
        @NotNull(message = "La cantidad es obligatoria")
        @Min(value = 0, message = "La cantidad no puede ser negativa") Integer recibido
) {}
