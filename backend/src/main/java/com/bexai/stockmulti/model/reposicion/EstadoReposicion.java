package com.bexai.stockmulti.model.reposicion;

/** Estado de un pedido de reposición. */
public enum EstadoReposicion {
    PENDIENTE,
    APROBADA,    // gerencia generó un despacho
    RECHAZADA    // gerencia lo rechazó con un motivo
}
