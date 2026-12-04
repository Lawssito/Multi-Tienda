package com.bexai.stockmulti.model.inventario;

/** Tipo de movimiento de stock. En AJUSTE la cantidad es el NUEVO total, no las unidades movidas. */
public enum TipoMovimiento {
    ENTRADA,
    SALIDA,
    AJUSTE
}
