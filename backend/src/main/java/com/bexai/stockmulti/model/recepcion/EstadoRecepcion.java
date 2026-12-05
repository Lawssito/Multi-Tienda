package com.bexai.stockmulti.model.recepcion;

/** Ciclo de vida de la recepción de una caja. */
public enum EstadoRecepcion {
    EN_CURSO,   // el operador sigue escaneando
    ENVIADA,    // las unidades buenas ya entraron al stock; espera revisión del encargado
    REVISADA    // el encargado decidió qué hacer con cada diferencia
}
