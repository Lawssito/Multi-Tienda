package com.bexai.multitienda.service.dto

import com.bexai.multitienda.model.TipoMovimiento

/*
 * DTO de sucursales, productos, stock y movimientos.
 * Mismos nombres que los records del backend (dto/inventario y model/sucursal).
 * Los id vienen como Long (en Java son Long); las fechas como milisegundos.
 */

// ---------- Sucursales ----------

data class SucursalDto(val id: Long, val nombre: String, val direccion: String?, val activa: Boolean)

// POST /api/sucursales y PUT /api/sucursales/{id}
data class SucursalRequest(val nombre: String, val direccion: String, val activa: Boolean = true)

// ---------- Productos ----------

data class ProductoDto(
    val id: Long,
    val nombre: String,
    val codigoBarras: String?,
    val categoria: String?,
    val stockMinimo: Int,
    val stockTotal: Int          // suma del stock de todas las sucursales
)

// POST /api/productos y PUT /api/productos/{id}
data class ProductoRequest(val nombre: String, val codigoBarras: String, val categoria: String, val stockMinimo: Int)

// ---------- Stock ----------

data class StockDto(
    val productoId: Long,
    val nombre: String,
    val codigoBarras: String?,
    val categoria: String?,
    val stockMinimo: Int,
    val sucursalId: Long,
    val sucursalNombre: String,
    val cantidad: Int,
    val bajoMinimo: Boolean
)

// ---------- Movimientos ----------

data class MovimientoDto(
    val id: Long,
    val productoId: Long,
    val productoNombre: String,
    val codigoBarras: String?,
    val sucursalId: Long,
    val sucursalNombre: String,
    val tipo: TipoMovimiento,    // Gson convierte "ENTRADA" al enum
    val cantidad: Int,
    val motivo: String?,
    val stockAnterior: Int,
    val stockPosterior: Int,     // stock de la sucursal después del movimiento
    val fechaHora: Long,
    val usuarioNombre: String?
)

// POST /api/movimientos
data class MovimientoRequest(
    val productoId: Long,
    val sucursalId: Long,
    val tipo: TipoMovimiento,
    val cantidad: Int,
    val motivo: String?
)

// PUT /api/movimientos/{id}: corrige la cantidad (y el motivo en un ajuste)
data class CantidadRequest(val cantidad: Int, val motivo: String?)
