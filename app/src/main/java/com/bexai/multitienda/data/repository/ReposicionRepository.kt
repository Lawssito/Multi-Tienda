package com.bexai.multitienda.data.repository

import androidx.room.withTransaction
import com.bexai.multitienda.data.local.AppDatabase
import com.bexai.multitienda.model.AlertaRevisada
import com.bexai.multitienda.model.EstadoReposicion
import com.bexai.multitienda.model.Reposicion
import com.bexai.multitienda.service.ApiService
import com.bexai.multitienda.service.RetrofitService
import com.bexai.multitienda.service.dto.AlertaRevisadaRequest
import com.bexai.multitienda.service.dto.AprobarReposicionRequest
import com.bexai.multitienda.service.dto.MotivoRequest
import com.bexai.multitienda.service.dto.ReposicionDto
import com.bexai.multitienda.service.dto.ReposicionRequest

/** Los QR de las cajas (despachos) empiezan con este prefijo, por ejemplo "DSP-0042". */
private const val PREFIJO_DESPACHO = "DSP-"

/**
 * ReposicionRepository: reposiciones y alertas revisadas contra el BACKEND, con copia en Room.
 *
 * - El encargado declara una reposición; gerencia la aprueba (el backend crea el despacho)
 *   o la rechaza con un motivo.
 * - Gerencia marca alertas como revisadas; la marca queda en el backend para todos.
 * Las pantallas siguen leyendo Room, igual que antes.
 */
class ReposicionRepository(
    private val db: AppDatabase,
    private val api: ApiService = RetrofitService.api
) {
    private val reposicionDao = db.reposicionDao()
    private val alertaDao = db.alertaRevisadaDao()

    private fun ReposicionDto.aReposicion() = Reposicion(
        id = id.toInt(),
        sucursalId = sucursalId.toInt(),
        productoId = productoId.toInt(),
        cantidad = cantidad,
        urgente = urgente,
        nota = nota.orEmpty(),
        fecha = fecha ?: 0L,
        revisada = estado != EstadoReposicion.PENDIENTE,
        estado = estado,
        motivoRechazo = motivoRechazo,
        despachoCodigo = despachoCodigo
    )

    // ---------- Reposiciones ----------

    /** Reposiciones de una sucursal (encargado) o de todas con null (gerencia). */
    suspend fun sincronizar(sucursalId: Int?) {
        val lista = llamar { api.listarReposiciones(sucursalId?.toLong()) }
        db.withTransaction {
            // Solo productos que existen en Room (la reposición tiene clave foránea al producto)
            val productos = db.productoDao().ids().toSet()
            reposicionDao.guardarTodas(lista.filter { it.productoId.toInt() in productos }.map { it.aReposicion() })
            reposicionDao.borrarExcepto(sucursalId, lista.map { it.id.toInt() })
        }
    }

    /** El encargado envía a gerencia un pedido de reposición. */
    suspend fun declarar(sucursalId: Int, productoId: Int, cantidad: Int, urgente: Boolean, nota: String) {
        val dto = llamar {
            api.crearReposicion(
                ReposicionRequest(sucursalId.toLong(), productoId.toLong(), cantidad, urgente, nota.trim().ifBlank { null })
            )
        }
        reposicionDao.guardar(dto.aReposicion())
    }

    /** Quita del historial una reposición ya resuelta (las pendientes no se pueden eliminar). */
    suspend fun eliminar(id: Int) {
        llamarSinRespuesta { api.eliminarReposicion(id.toLong()) }
        reposicionDao.eliminar(id)
    }

    /** Gerencia aprueba: el backend crea el despacho. Devuelve su código DSP-NNNN. */
    suspend fun aprobar(id: Int, cantidad: Int, proveedor: String): String {
        val dto = llamar { api.aprobarReposicion(id.toLong(), AprobarReposicionRequest(cantidad, proveedor.trim().ifBlank { null })) }
        reposicionDao.guardar(dto.aReposicion())
        val codigo = dto.despachoCodigo.orEmpty()
        // Trae a Room el despacho nuevo (alertas de mínimo con caja en camino)
        intentar { RecepcionRepository(db, api).buscarDespacho(codigo, PREFIJO_DESPACHO) }
        return codigo
    }

    /** Gerencia rechaza con un motivo, que el encargado verá en sus Alertas. */
    suspend fun rechazar(id: Int, motivo: String) {
        val dto = llamar { api.rechazarReposicion(id.toLong(), MotivoRequest(motivo.trim())) }
        reposicionDao.guardar(dto.aReposicion())
    }

    // ---------- Alertas revisadas (gerencia) ----------

    suspend fun sincronizarAlertas() {
        val lista = llamar { api.alertasRevisadas() }
        db.withTransaction {
            alertaDao.borrarTodas()
            alertaDao.insertarTodas(lista.map { AlertaRevisada(it.clave, it.fecha ?: 0L, it.nota.orEmpty()) })
        }
    }

    /** Marca una alerta (mínimo, descalce o caja) como revisada, con una nota opcional. */
    suspend fun marcarAlerta(clave: String, nota: String) {
        val dto = llamar { api.marcarAlerta(AlertaRevisadaRequest(clave, nota.trim().ifBlank { null })) }
        alertaDao.insertar(AlertaRevisada(dto.clave, dto.fecha ?: System.currentTimeMillis(), dto.nota.orEmpty()))
    }
}
