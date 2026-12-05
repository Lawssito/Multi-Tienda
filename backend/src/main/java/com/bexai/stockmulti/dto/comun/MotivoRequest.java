package com.bexai.stockmulti.dto.comun;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

/** Un motivo obligatorio (rechazar una reposición). */
public record MotivoRequest(
        @NotBlank(message = "El motivo es obligatorio")
        @Size(max = 200, message = "El motivo no puede superar 200 caracteres") String motivo
) {}
