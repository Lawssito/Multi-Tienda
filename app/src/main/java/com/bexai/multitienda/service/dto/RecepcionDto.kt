package com.bexai.multitienda.service.dto

import com.bexai.multitienda.model.EstadoRecepcion

// =====================================================================
// DTO de despachos (cajas) y recepciones: mismos campos que los record del backend (dto/recepcion).
// =====================================================================

/** Despacho con sus líneas y totales (productos distintos y unidades). */
data class DespachoDto(
    val id: Long,
    val codigo: String,
    val proveedor: String,
    val guia: String?,
    val sucursalId: Long,
    val sucursalNombre: String,
    val fechaCreacion: Long?,
    val productos: Int,
    val unidades: Int,
    val lineas: List<LineaDespachoDto>
)

data class LineaDespachoDto(val productoId: Long, val nombre: String, val codigoBarras: String?, val esperado: Int)

/** Crear un despacho (gerencia). El código DSP-NNNN lo genera el backend. */
data class DespachoRequest(
    val sucursalId: Long,
    val proveedor: String,
    val guia: String?,
    val lineas: List<LineaDespachoRequest>
)

data class LineaDespachoRequest(val productoId: Long, val esperado: Int)

/** Recepción de una caja con sus líneas. */
data class RecepcionDto(
    val id: Long,
    val despachoId: Long,
    val codigo: String,
    val proveedor: String,
    val guia: String?,
    val sucursalId: Long,
    val estado: EstadoRecepcion,
    val fechaInicio: Long?,
    val fechaEnvio: Long?,
    val lineas: List<LineaRecepcionDto>
)

/** Línea de una recepción. decision: RECLAMAR, ESPERAR, DEVOLVER, BAJA, LIBERAR o ACEPTAR. */
data class LineaRecepcionDto(
    val detalleId: Long,
    val productoId: Long,
    val nombre: String,
    val codigoBarras: String?,
    val esperado: Int,
    val recibido: Int,
    val danado: Int,
    val motivoDanado: String?,
    val nota: String?,
    val decision: String?
)

/** Resultado de una lectura: la línea actualizada y si el producto no venía en la caja. */
data class LecturaRecepcionDto(val linea: LineaRecepcionDto, val noEsperado: Boolean)

/** Línea con problema de una caja ya revisada (incidencias de gerencia). */
data class IncidenciaDto(val detalleId: Long, val recepcionId: Long, val sucursalId: Long, val productoId: Long)

data class IniciarRecepcionRequest(val codigoDespacho: String, val sucursalId: Long)

data class RecibirRequest(val codigoBarras: String)

data class FijarRecibidoRequest(val recibido: Int)

data class DanadoRequest(val cantidad: Int, val motivo: String?, val nota: String?)

data class DecisionRequest(val decision: String)
