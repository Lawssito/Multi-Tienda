package com.bexai.stockmulti.model.recepcion;

/** Lo que el encargado decide para una línea con problema de una recepción. */
public enum DecisionRecepcion {
    RECLAMAR,   // reclamar el faltante al proveedor
    ESPERAR,    // esperar un segundo envío
    DEVOLVER,   // devolver al proveedor (en un sobrante, saca esas unidades del stock)
    BAJA,       // dar de baja (merma)
    LIBERAR,    // los dañados sí entran al stock
    ACEPTAR     // aceptar el sobrante
}
