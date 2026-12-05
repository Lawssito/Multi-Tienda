package com.bexai.stockmulti.dto.comun;

import jakarta.validation.constraints.NotNull;

/** Solo la sucursal (iniciar un conteo). */
public record IdSucursalRequest(@NotNull(message = "La sucursal es obligatoria") Long sucursalId) {}
