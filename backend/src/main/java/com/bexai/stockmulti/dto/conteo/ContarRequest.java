package com.bexai.stockmulti.dto.conteo;

import jakarta.validation.constraints.Min;

/**
 * Guardar lo contado de un producto. contado = null deja el producto "sin contar".
 * recontar = true lo marca para volver a contarlo.
 */
public record ContarRequest(
        @Min(value = 0, message = "La cantidad no puede ser negativa") Integer contado,
        boolean recontar
) {}
