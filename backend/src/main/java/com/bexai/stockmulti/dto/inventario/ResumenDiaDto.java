package com.bexai.stockmulti.dto.inventario;

/** Totales del día en una sucursal (tarjeta "Hoy" del operador). */
public record ResumenDiaDto(int entradas, int salidas, int movimientos, int contados) {}
