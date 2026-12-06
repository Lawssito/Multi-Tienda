package com.bexai.multitienda.data.repository

import androidx.room.withTransaction
import com.bexai.multitienda.data.local.AppDatabase
import com.bexai.multitienda.model.Conteo
import com.bexai.multitienda.model.ConteoDetalle
import com.bexai.multitienda.model.EstadoConteo
import com.bexai.multitienda.model.LineaConteo
import com.bexai.multitienda.service.ApiService
import com.bexai.multitienda.service.RetrofitService
import com.bexai.multitienda.service.dto.ContarRequest
import com.bexai.multitienda.service.dto.ConteoDto
import com.bexai.multitienda.service.dto.IdSucursalRequest
import com.bexai.multitienda.service.dto.LineaConteoDto
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

/**
 * ConteoRepository: conteos masivos contra el BACKEND, con copia en Room.
 *
 * El operador inicia, cuenta y envía (estado ENVIADO). El stock NO cambia al enviar: solo
 * cambia cuando el encargado aprueba, y eso lo hace el backend en una sola transacción.
 *
 * - Cada acción va primero al backend; con su respuesta se actualiza la copia en Room.
 * - Las pantallas siguen leyendo Room (Flow), igual que antes.
 * - Solo se puede aprobar o rechazar un conteo ENVIADO: el backend responde 409 si no lo está,
 *   así un doble toque no aplica los ajustes dos veces.
 */
class ConteoRepository(
    private val db: AppDatabase,
    private val api: ApiService = RetrofitService.api
) {

    private val conteoDao = db.conteoDao()

    // ---------- Lectura (Room) ----------

    fun enviados(sucursalId: Int): Flow<List<Conteo>> = conteoDao.enviados(sucursalId)

    /** Líneas contadas cuya diferencia (contado - sistema) no es cero. */
    fun diferencias(conteoId: Int): Flow<List<LineaConteo>> =
        conteoDao.lineas(conteoId).map { lineas -> lineas.filter { it.diferencia != 0 } }

    /** Último conteo enviado por el operador, sea cual sea su estado actual. */
    fun ultimoConteo(sucursalId: Int): Flow<Conteo?> = conteoDao.ultimoEnviadoOAprobado(sucursalId)

    // ---------- Conversión DTO -> modelo de Room ----------

    private fun ConteoDto.aConteo() = Conteo(
        id = id.toInt(),
        sucursalId = sucursalId.toInt(),
        estado = estado,
        fechaInicio = fechaInicio ?: 0L,
        fechaEnvio = fechaEnvio
    )

    // En Room "recontar" se guarda como actualizado = RECONTAR (-1)
    private fun LineaConteoDto.aDetalle(conteoId: Int, id: Int = 0) = ConteoDetalle(
        id = id,
        conteoId = conteoId,
        productoId = productoId.toInt(),
        contado = contado,
        sistema = sistema,
        actualizado = if (recontar) ConteoDetalle.RECONTAR else actualizado ?: 0L
    )

    /** Guarda el conteo y reemplaza sus líneas por las del backend. */
    private suspend fun guardarLocal(dto: ConteoDto) = db.withTransaction {
        val conteoId = dto.id.toInt()
        conteoDao.guardarConteo(dto.aConteo())
        conteoDao.borrarDetalles(conteoId)
        // Solo productos que existen en Room (la línea tiene clave foránea al producto)
        val productos = db.productoDao().ids().toSet()
        conteoDao.guardarDetalles(
            dto.lineas.filter { it.productoId.toInt() in productos }.map { it.aDetalle(conteoId) }
        )
    }

    // ---------- Operador ----------

    /** Retoma el conteo en curso de la sucursal o crea uno nuevo (el backend congela el stock). */
    suspend fun iniciar(sucursalId: Int): Conteo {
        val dto = llamar { api.iniciarConteo(IdSucursalRequest(sucursalId.toLong())) }
        guardarLocal(dto)
        conteoDao.borrarOtrosEnCurso(sucursalId, dto.id.toInt())
        return dto.aConteo()
    }

    /**
     * Guarda lo contado de un producto. [contado] = null lo deja "sin contar";
     * [recontar] = true lo marca para volver a contarlo.
     */
    suspend fun contar(conteoId: Int, productoId: Int, contado: Int?, recontar: Boolean = false) {
        val linea = llamar {
            api.contar(conteoId.toLong(), productoId.toLong(), ContarRequest(contado, recontar))
        }
        val previo = conteoDao.buscarDetalle(conteoId, productoId)
        conteoDao.guardarDetalle(linea.aDetalle(conteoId, previo?.id ?: 0))
    }

    /** Envía el conteo al encargado: pasa a ENVIADO y el stock todavía no cambia. */
    suspend fun enviar(conteoId: Int) {
        guardarLocal(llamar { api.enviarConteo(conteoId.toLong()) })
    }

    // ---------- Encargado ----------

    /** @return true si se aprobó; false si en la copia local ya no estaba ENVIADO. */
    suspend fun aprobar(conteoId: Int): Boolean {
        if (conteoDao.buscar(conteoId)?.estado != EstadoConteo.ENVIADO) return false
        guardarLocal(llamar { api.aprobarConteo(conteoId.toLong()) })
        // El backend registró los ajustes "Conteo masivo": se trae el stock y los movimientos nuevos
        intentar {
            val inventario = InventarioRepository(db, api)
            inventario.sincronizarCatalogo()
            inventario.sincronizarMovimientos()
        }
        return true
    }

    /** @return true si se rechazó; false si en la copia local ya no estaba ENVIADO. */
    suspend fun rechazar(conteoId: Int): Boolean {
        if (conteoDao.buscar(conteoId)?.estado != EstadoConteo.ENVIADO) return false
        guardarLocal(llamar { api.rechazarConteo(conteoId.toLong()) })
        return true
    }

    // ---------- Sincronización (backend -> Room) ----------

    /** Conteos por aprobar y último conteo enviado de una sucursal (pantallas del encargado). */
    suspend fun sincronizarSucursal(sucursalId: Int) {
        val pendientes = llamar { api.listarConteos(sucursalId.toLong()) }
        pendientes.forEach { guardarLocal(it) }
        conteoDao.borrarEnviadosExcepto(sucursalId, pendientes.map { it.id.toInt() })
        // 404 si la sucursal todavía no tiene conteos enviados: no es un error
        intentar { guardarLocal(llamar { api.ultimoConteo(sucursalId.toLong()) }) }
    }

    /** Trae los conteos que tienen descalces (alertas de gerencia). */
    suspend fun sincronizarDescalces() {
        llamar { api.descalces() }
            .map { it.conteoId }
            .distinct()
            .forEach { id -> guardarLocal(llamar { api.obtenerConteo(id) }) }
    }
}
