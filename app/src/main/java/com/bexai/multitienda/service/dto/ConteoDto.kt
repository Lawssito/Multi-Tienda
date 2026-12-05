package com.bexai.multitienda.service.dto

import com.bexai.multitienda.model.EstadoConteo

// =====================================================================
// DTO de conteos masivos: mismos campos que los record del backend (dto/conteo).
// =====================================================================

/** Conteo con todas sus líneas. Las fechas vienen en milisegundos. */
data class ConteoDto(
    val id: Long,
    val sucursalId: Long,
    val sucursalNombre: String,
    val estado: EstadoConteo,
    val fechaInicio: Long?,
    val fechaEnvio: Long?,
    val usuarioNombre: String?,
    val totalProductos: Int,
    val contados: Int,
    val lineas: List<LineaConteoDto>
)

/** Un producto del conteo. contado = null: todavía no se cuenta. */
data class LineaConteoDto(
    val productoId: Long,
    val nombre: String,
    val codigoBarras: String?,
    val sistema: Int,
    val contado: Int?,
    val diferencia: Int,
    val recontar: Boolean,
    val actualizado: Long?
)

/** Producto de un conteo enviado donde lo contado no coincide con el sistema (alertas de gerencia). */
data class DescalceDto(
    val conteoId: Long,
    val sucursalId: Long,
    val sucursalNombre: String,
    val productoId: Long,
    val nombre: String,
    val sistema: Int,
    val contado: Int,
    val fecha: Long?
)

/** Iniciar un conteo: solo la sucursal. */
data class IdSucursalRequest(val sucursalId: Long)

/** Guardar lo contado de un producto. contado = null lo deja "sin contar". */
data class ContarRequest(val contado: Int?, val recontar: Boolean = false)
