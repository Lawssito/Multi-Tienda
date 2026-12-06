package com.bexai.stockmulti.model.usuario;

/**
 * Los 4 roles de StockMulti, cada uno con privilegios distintos:
 * - OPERADOR: registra entradas, salidas, ajustes y conteos en la sucursal que elige.
 * - ENCARGADO: revisa diferencias y alertas de SU sucursal (fija).
 * - GERENCIA: ve todas las sucursales, reportes y gestiona tiendas.
 * - ADMINISTRADOR: aprueba cuentas nuevas y asigna rol y sucursal.
 */
public enum Rol {
    OPERADOR,
    ENCARGADO,
    GERENCIA,
    ADMINISTRADOR
}
