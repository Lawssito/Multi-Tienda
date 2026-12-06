package com.bexai.stockmulti.dto.recepcion;

import jakarta.validation.constraints.NotBlank;

/** Una lectura del escáner durante la recepción: suma 1 unidad recibida. */
public record RecibirRequest(@NotBlank(message = "El código de barras es obligatorio") String codigoBarras) {}
