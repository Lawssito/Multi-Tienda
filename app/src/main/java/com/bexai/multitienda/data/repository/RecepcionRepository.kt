package com.bexai.multitienda.data.repository

import androidx.room.withTransaction
import com.bexai.multitienda.data.local.AppDatabase
import com.bexai.multitienda.model.Despacho
import com.bexai.multitienda.model.DespachoDetalle
import com.bexai.multitienda.model.EstadoRecepcion
import com.bexai.multitienda.model.LineaRecepcion
import com.bexai.multitienda.model.Producto
import com.bexai.multitienda.model.Recepcion
import com.bexai.multitienda.model.RecepcionDetalle
import com.bexai.multitienda.model.RecepcionPendiente
import com.bexai.multitienda.service.ApiService
import com.bexai.multitienda.service.RetrofitService
import com.bexai.multitienda.service.dto.DanadoRequest
import com.bexai.multitienda.service.dto.DecisionRequest
import com.bexai.multitienda.service.dto.DespachoDto
import com.bexai.multitienda.service.dto.DespachoRequest
import com.bexai.multitienda.service.dto.FijarRecibidoRequest
import com.bexai.multitienda.service.dto.IniciarRecepcionRequest
import com.bexai.multitienda.service.dto.LineaDespachoRequest
import com.bexai.multitienda.service.dto.LineaRecepcionDto
import com.bexai.multitienda.service.dto.RecepcionDto
import com.bexai.multitienda.service.dto.RecibirRequest
import kotlinx.coroutines.flow.Flow

/** Lo que el encargado puede decidir por línea de una recepción (mismos nombres que en el backend). */
object DecisionRecepcion {
    const val RECLAMAR = "RECLAMAR"   // reclamar el faltante al proveedor
    const val ESPERAR = "ESPERAR"     // esperar un segundo envío
    const val DEVOLVER = "DEVOLVER"   // devolver al proveedor
    const val BAJA = "BAJA"           // dar de baja (merma)
    const val LIBERAR = "LIBERAR"     // los dañados sí suman al stock
    const val ACEPTAR = "ACEPTAR"     // aceptar el sobrante
}

/** Resultado de escanear un producto dentro de una recepción. */
data class LecturaRecepcion(val linea: LineaRecepcion, val noEsperado: Boolean)

/**
 * RecepcionRepository: despachos (cajas) y su recepción contra el BACKEND, con copia en Room.
 *
 * El operador escanea y marca dañados; el stock NO cambia hasta [enviar]. Al enviar, el backend
 * suma al stock solo las unidades buenas. Faltantes, sobrantes y dañados los resuelve después
 * el encargado con [decidir] y [marcarRevisada].
 *
 * Cada acción va primero al backend; con su respuesta se actualiza Room, que es lo que leen
 * las pantallas. Room guarda los mismos id del backend (también el de cada línea).
 */
class RecepcionRepository(
    private val db: AppDatabase,
    private val api: ApiService = RetrofitService.api
) {

    private val dao = db.recepcionDao()
    private val despachoDao = db.despachoDao()

    // ---------- Lectura (Room) ----------

    fun lineas(recepcionId: Int): Flow<List<LineaRecepcion>> = dao.lineas(recepcionId)

    suspend fun lineasUnaVez(recepcionId: Int): List<LineaRecepcion> = dao.lineasUnaVez(recepcionId)

    suspend fun recepcion(id: Int): Recepcion? = dao.buscar(id)

    fun pendientes(sucursalId: Int): Flow<List<RecepcionPendiente>> = dao.pendientes(sucursalId)

    // ---------- Conversión DTO -> modelo de Room ----------

    private fun LineaRecepcionDto.aDetalle(recepcionId: Int) = RecepcionDetalle(
        id = detalleId.toInt(),
        recepcionId = recepcionId,
        productoId = productoId.toInt(),
        esperado = esperado,
        recibido = recibido,
        danado = danado,
        motivoDanado = motivoDanado,
        nota = nota,
        decision = decision
    )

    private fun LineaRecepcionDto.aLinea() = LineaRecepcion(
        detalleId = detalleId.toInt(),
        productoId = productoId.toInt(),
        nombre = nombre,
        codigoBarras = codigoBarras.orEmpty(),
        esperado = esperado,
        recibido = recibido,
        danado = danado,
        motivoDanado = motivoDanado,
        nota = nota,
        decision = decision
    )

    // ---------- Guardar en Room lo que devolvió el backend ----------

    /** Guarda el despacho y reemplaza sus líneas. */
    private suspend fun guardarDespacho(dto: DespachoDto): Despacho = db.withTransaction {
        val despacho = Despacho(
            id = dto.id.toInt(),
            codigo = dto.codigo,
            proveedor = dto.proveedor,
            guia = dto.guia.orEmpty(),
            sucursalId = dto.sucursalId.toInt()
        )
        despachoDao.borrarMismoCodigo(dto.codigo, despacho.id)
        despachoDao.guardar(despacho)
        despachoDao.borrarDetalles(despacho.id)
        // Solo productos que existen en Room (la línea tiene clave foránea al producto)
        val productos = db.productoDao().ids().toSet()
        despachoDao.guardarDetalles(
            dto.lineas.filter { it.productoId.toInt() in productos }.map {
                DespachoDetalle(despachoId = despacho.id, productoId = it.productoId.toInt(), esperado = it.esperado)
            }
        )
        despacho
    }

    /** Guarda la recepción y reemplaza sus líneas. Si falta su despacho en Room, primero lo trae. */
    private suspend fun guardarRecepcion(dto: RecepcionDto) {
        if (despachoDao.buscar(dto.despachoId.toInt()) == null) {
            guardarDespacho(llamar { api.despachoPorCodigo(dto.codigo) })
        }
        db.withTransaction {
            val id = dto.id.toInt()
            dao.guardar(
                Recepcion(
                    id = id,
                    despachoId = dto.despachoId.toInt(),
                    sucursalId = dto.sucursalId.toInt(),
                    estado = dto.estado,
                    fechaInicio = dto.fechaInicio ?: 0L,
                    fechaEnvio = dto.fechaEnvio
                )
            )
            dao.borrarDetalles(id)
            val productos = db.productoDao().ids().toSet()
            dao.guardarDetalles(dto.lineas.filter { it.productoId.toInt() in productos }.map { it.aDetalle(id) })
        }
    }

    /** Después de mover stock en el backend se traen el stock y los movimientos nuevos. */
    private suspend fun refrescarInventario() = intentar {
        val inventario = InventarioRepository(db, api)
        inventario.sincronizarCatalogo()
        inventario.sincronizarMovimientos()
    }

    // ---------- Despachos ----------

    /**
     * Busca la caja por el código de su QR: primero en Room y, si no está y tiene forma de
     * despacho (DSP-...), en el backend. null si no existe.
     */
    suspend fun buscarDespacho(codigo: String, prefijo: String): Despacho? {
        val limpio = codigo.trim()
        despachoDao.buscarPorCodigo(limpio)?.let { return it }
        if (!limpio.startsWith(prefijo, ignoreCase = true)) return null
        return try {
            guardarDespacho(llamar { api.despachoPorCodigo(limpio) })
        } catch (e: SinConexion) {
            throw e
        } catch (e: ErrorUsuario) {
            null   // 404: no existe una caja con ese código
        }
    }

    /** Crea un despacho de un producto hacia una sucursal (gerencia). Devuelve el código DSP-NNNN. */
    suspend fun crearDespacho(productoId: Int, sucursalId: Int, cantidad: Int, proveedor: String): String {
        val dto = llamar {
            api.crearDespacho(
                DespachoRequest(
                    sucursalId = sucursalId.toLong(),
                    proveedor = proveedor.trim().ifBlank { "Proveedor" },
                    guia = null,
                    lineas = listOf(LineaDespachoRequest(productoId.toLong(), cantidad))
                )
            )
        }
        guardarDespacho(dto)
        return dto.codigo
    }

    /** Despachos por recibir (de una sucursal, o de todas con null). */
    suspend fun sincronizarDespachos(sucursalId: Int?) {
        val lista = llamar { api.despachosPendientes(sucursalId?.toLong()) }
        lista.forEach { guardarDespacho(it) }
        despachoDao.borrarRecibidosExcepto(lista.map { it.id.toInt() }, sucursalId)
    }

    // ---------- Operador ----------

    /** Retoma la recepción en curso de esa caja en esta sucursal o crea una nueva. */
    suspend fun iniciar(despachoId: Int, sucursalId: Int): Int {
        val despacho = despachoDao.buscar(despachoId) ?: throw ErrorUsuario("La caja ya no existe")
        val dto = llamar { api.iniciarRecepcion(IniciarRecepcionRequest(despacho.codigo, sucursalId.toLong())) }
        guardarRecepcion(dto)
        dao.borrarOtrasEnCurso(despachoId, sucursalId, dto.id.toInt())
        return dto.id.toInt()
    }

    /** Suma 1 recibida. Si el producto no venía en el despacho, el backend crea la línea con esperado 0. */
    suspend fun recibir(recepcionId: Int, producto: Producto): LecturaRecepcion {
        val lectura = llamar { api.recibir(recepcionId.toLong(), RecibirRequest(producto.codigoBarras)) }
        dao.guardarDetalle(lectura.linea.aDetalle(recepcionId))
        return LecturaRecepcion(lectura.linea.aLinea(), lectura.noEsperado)
    }

    /**
     * Fija las unidades recibidas de un producto (hoja "Cambiar cantidad"). Si el producto no
     * venía en el despacho y queda en 0, el backend elimina la línea.
     */
    suspend fun fijarRecibido(recepcionId: Int, productoId: Int, cantidad: Int) {
        guardarRecepcion(
            llamar { api.fijarRecibido(recepcionId.toLong(), productoId.toLong(), FijarRecibidoRequest(cantidad)) }
        )
    }

    /**
     * Marca unidades dañadas de una línea. [cantidad] va de 0 (quita la marca) a lo recibido;
     * con cantidad mayor que 0 el motivo es obligatorio.
     * @return null si está bien, o el mensaje de error.
     */
    suspend fun marcarDanado(detalleId: Int, cantidad: Int, motivo: String, nota: String): String? {
        val detalle = dao.buscarDetallePorId(detalleId) ?: return "La línea ya no existe"
        if (cantidad < 0 || cantidad > detalle.recibido) return "Máximo ${detalle.recibido} (las recibidas)"
        if (cantidad > 0 && motivo.isBlank()) return "Elige un motivo"
        return try {
            val linea = llamar {
                api.marcarDanado(
                    detalleId.toLong(),
                    DanadoRequest(cantidad, motivo.ifBlank { null }, nota.trim().ifBlank { null })
                )
            }
            dao.guardarDetalle(linea.aDetalle(detalle.recepcionId))
            null
        } catch (e: ErrorUsuario) {
            e.message
        }
    }

    /** Envía la recepción: el backend suma al stock las unidades buenas. */
    suspend fun enviar(recepcionId: Int) {
        guardarRecepcion(llamar { api.enviarRecepcion(recepcionId.toLong()) })
        refrescarInventario()
    }

    // ---------- Encargado ----------

    /** Recepciones enviadas que esperan revisión en una sucursal. */
    suspend fun sincronizarPendientes(sucursalId: Int) {
        val lista = llamar { api.listarRecepciones(sucursalId.toLong()) }
        lista.forEach { guardarRecepcion(it) }
        dao.borrarEnviadasExcepto(sucursalId, lista.map { it.id.toInt() })
    }

    /**
     * Guarda lo que decidió el encargado para una línea. LIBERAR (dañados que sí entran) y
     * DEVOLVER (sobrante) mueven stock: el backend registra esos movimientos.
     */
    suspend fun decidir(detalleId: Int, decision: String) {
        val detalle = dao.buscarDetallePorId(detalleId) ?: return
        val linea = llamar { api.decidir(detalleId.toLong(), DecisionRequest(decision)) }
        dao.guardarDetalle(linea.aDetalle(detalle.recepcionId))
        refrescarInventario()
    }

    /** Marca la recepción revisada. Solo si cada línea con problema tiene una decisión. */
    suspend fun marcarRevisada(recepcionId: Int): Boolean {
        val recepcion = dao.buscar(recepcionId)
        if (recepcion == null || recepcion.estado != EstadoRecepcion.ENVIADA) return false
        if (dao.lineasUnaVez(recepcionId).any { it.conProblema && it.decision == null }) return false
        guardarRecepcion(llamar { api.marcarRevisada(recepcionId.toLong()) })
        return true
    }

    // ---------- Gerencia ----------

    /** Trae las recepciones revisadas que tienen líneas con problema (incidencias de cajas). */
    suspend fun sincronizarIncidencias() {
        llamar { api.incidencias() }
            .map { it.recepcionId }
            .distinct()
            .forEach { id -> guardarRecepcion(llamar { api.obtenerRecepcion(id) }) }
    }
}
