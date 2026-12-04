package com.bexai.stockmulti.dto.recepcion;

import com.bexai.stockmulti.model.recepcion.DecisionRecepcion;
import jakarta.validation.constraints.NotNull;

public record DecisionRequest(@NotNull(message = "La decisión es obligatoria") DecisionRecepcion decision) {}
