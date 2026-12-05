package com.bexai.stockmulti.model.conteo;

/** Ciclo de vida de un conteo masivo. */
public enum EstadoConteo {
    EN_CURSO,   // el operador sigue contando
    ENVIADO,    // esperando revisión del encargado
    APROBADO,   // el encargado aprobó: el stock quedó igual a lo contado
    RECHAZADO   // el encargado lo rechazó: el stock no cambió
}
