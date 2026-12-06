package com.bexai.multitienda.service.dto

// =====================================================================
// DTO de reposiciones y alertas revisadas: mismos campos que los record del backend (dto/reposicion).
// =====================================================================

/** Pedido de reposición. estado: PENDIENTE, APROBADA o RECHAZADA. */
data class ReposicionDto(
    val id: Long,
    val sucursalId: Long,
    val sucursalNombre: String,
    val productoId: Long,
    val productoNombre: String,
    val cantidad: Int,
    val urgente: Boolean,
    val nota: String?,
    val fecha: Long?,
    val estado: String,
    val motivoRechazo: String?,
    val despachoCodigo: String?,
    val usuarioNombre: String?
)

/** El encargado declara una reposición para su sucursal. */
data class ReposicionRequest(
    val sucursalId: Long,
    val productoId: Long,
    val cantidad: Int,
    val urgente: Boolean,
    val nota: String?
)

/** Gerencia aprueba: el backend crea el despacho DSP-NNNN. */
data class AprobarReposicionRequest(val cantidad: Int, val proveedor: String?)

/** Motivo de un rechazo. */
data class MotivoRequest(val motivo: String)

/** Marca de "revisada" que deja gerencia en una alerta, por ejemplo clave "MIN:3:1". */
data class AlertaRevisadaDto(val clave: String, val fecha: Long?, val nota: String?)

data class AlertaRevisadaRequest(val clave: String, val nota: String?)
