package com.bexai.stockmulti.dto.reposicion;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

/** Gerencia marca una alerta como revisada. clave ej: "MIN:3:1" (producto 3, sucursal 1). */
public record AlertaRevisadaRequest(
        @NotBlank(message = "La clave es obligatoria")
        @Size(max = 60, message = "La clave no puede superar 60 caracteres") String clave,
        @Size(max = 200, message = "La nota no puede superar 200 caracteres") String nota
) {}
