package com.bexai.multitienda.data.repository

import androidx.room.withTransaction
import com.bexai.multitienda.data.local.AppDatabase
import com.bexai.multitienda.data.sesion.SesionUsuario
import com.bexai.multitienda.model.Movimiento
import com.bexai.multitienda.model.Producto
import com.bexai.multitienda.model.Rol
import com.bexai.multitienda.model.StockSucursal
import com.bexai.multitienda.model.Sucursal
import com.bexai.multitienda.model.TipoMovimiento
import com.bexai.multitienda.service.ApiService
import com.bexai.multitienda.service.RetrofitService
import com.bexai.multitienda.service.dto.CantidadRequest
import com.bexai.multitienda.service.dto.MovimientoDto
import com.bexai.multitienda.service.dto.MovimientoRequest
import com.bexai.multitienda.service.dto.ProductoDto
import com.bexai.multitienda.service.dto.ProductoRequest
import com.bexai.multitienda.service.dto.StockDto
import com.bexai.multitienda.service.dto.SucursalDto
import com.bexai.multitienda.service.dto.SucursalRequest
import java.util.Date

/** Resultado de registrar o corregir un movimiento en el backend. */
data class MovimientoGuardado(val id: Int, val stockPosterior: Int)

/**
 * InventarioRepository: sucursales, productos, stock y movimientos contra el BACKEND.
 *
 * - sincronizar...(): trae los datos del backend y los guarda en Room con los MISMOS id.
 *   Las pantallas siguen leyendo Room (Flow), así se actualizan solas y funcionan sin conexión.
 * - Las escrituras (registrar un movimiento, crear una sucursal...) van primero al backend;
 *   si responde bien, se actualiza la copia local con lo que devolvió.
 */
class InventarioRepository(
    private val db: AppDatabase,
    private val api: ApiService = RetrofitService.api
) {
    private val sucursalDao = db.sucursalDao()
    private val productoDao = db.productoDao()
    private val stockDao = db.stockSucursalDao()
    private val movimientoDao = db.movimientoDao()
    private val existencias = ExistenciasRepository(db)

    // ---------- Conversión DTO -> modelo de Room ----------

    private fun ProductoDto.aProducto() = Producto(
        id = id.toInt(),
        nombre = nombre,
        stock = stockTotal,
        codigoBarras = codigoBarras.orEmpty(),
        categoria = categoria.orEmpty(),
        stockMinimo = stockMinimo
    )

    private fun StockDto.aStock() = StockSucursal(productoId.toInt(), sucursalId.toInt(), cantidad)

    private fun MovimientoDto.aMovimiento() = Movimiento(
        id = id.toInt(),
        productoId = productoId.toInt(),
        sucursalId = sucursalId.toInt(),
        tipo = tipo,
        cantidad = cantidad,
        motivo = motivo,
        fechaHora = fechaHora
    )

    private fun SucursalDto.aSucursal(fecha: Date?) = Sucursal(
        id = id.toInt(),
        nombre = nombre,
        direccion = direccion.orEmpty(),
        activa = activa,
        fechaCreacion = fecha ?: Date()   // el backend no manda la fecha: se conserva la local
    )

    // ---------- Sincronización (backend -> Room) ----------

    /** Todo el inventario: sucursales, productos, stock y movimientos (en ese orden por las claves foráneas). */
    suspend fun sincronizar() {
        sincronizarSucursales()
        sincronizarCatalogo()
        sincronizarMovimientos()
    }

    /** Productos y stock: lo que necesita el escáner. */
    suspend fun sincronizarCatalogo() {
        sincronizarProductos()
        sincronizarStock()
    }

    suspend fun sincronizarSucursales() {
        val remotas = llamar { api.listarSucursales() }
        val fechas = sucursalDao.todas().associate { it.id to it.fechaCreacion }
        sucursalDao.guardarTodas(remotas.map { it.aSucursal(fechas[it.id.toInt()]) })
        sucursalDao.borrarExcepto(remotas.map { it.id.toInt() })
    }

    suspend fun sincronizarProductos() {
        val remotos = llamar { api.listarProductos() }
        productoDao.guardarTodos(remotos.map { it.aProducto() })
        productoDao.borrarExcepto(remotos.map { it.id.toInt() })
    }

    /** Gerencia y administrador ven todo de una vez; los demás roles se piden sucursal por sucursal. */
    suspend fun sincronizarStock() {
        val rol = SesionUsuario.usuario.value?.rol
        val filas = if (rol == Rol.GERENCIA || rol == Rol.ADMINISTRADOR) {
            llamar { api.stockGlobal() }
        } else {
            sucursalDao.todas().flatMap { s -> llamar { api.stockPorSucursal(s.id.toLong()) } }
        }
        db.withTransaction {
            stockDao.borrarTodos()
            stockDao.guardarTodos(filas.map { it.aStock() })
        }
    }

    suspend fun sincronizarMovimientos() {
        val lista = llamar { api.listarMovimientos() }
        db.withTransaction {
            movimientoDao.borrarTodos()
            movimientoDao.guardarTodos(lista.map { it.aMovimiento() })
        }
    }

    // ---------- Movimientos (escáner del operador) ----------

    /** Registra una entrada, salida o ajuste. El backend valida el stock y lo actualiza. */
    suspend fun registrarMovimiento(
        productoId: Int,
        sucursalId: Int,
        tipo: TipoMovimiento,
        cantidad: Int,
        motivo: String? = null
    ): MovimientoGuardado {
        val dto = llamar {
            api.registrarMovimiento(MovimientoRequest(productoId.toLong(), sucursalId.toLong(), tipo, cantidad, motivo))
        }
        guardarLocal(dto)
        return MovimientoGuardado(dto.id.toInt(), dto.stockPosterior)
    }

    /** Corrige la cantidad (y el motivo de un ajuste). El backend aplica al stock solo la diferencia. */
    suspend fun corregirMovimiento(id: Int, cantidad: Int, motivo: String? = null): MovimientoGuardado {
        val dto = llamar { api.corregirMovimiento(id.toLong(), CantidadRequest(cantidad, motivo)) }
        guardarLocal(dto)
        return MovimientoGuardado(dto.id.toInt(), dto.stockPosterior)
    }

    /** Deshace un movimiento ("Descartar"): el backend revierte el stock. */
    suspend fun eliminarMovimiento(id: Int, productoId: Int) {
        llamarSinRespuesta { api.eliminarMovimiento(id.toLong()) }
        movimientoDao.eliminar(id)
        refrescarStockProducto(productoId)
    }

    /** Guarda el movimiento en Room y deja el stock local igual al del backend. */
    private suspend fun guardarLocal(dto: MovimientoDto) {
        movimientoDao.guardar(dto.aMovimiento())
        existencias.fijar(dto.productoId.toInt(), dto.sucursalId.toInt(), dto.stockPosterior)
    }

    /** Vuelve a pedir el stock de un producto en todas las sucursales. */
    private suspend fun refrescarStockProducto(productoId: Int) {
        val filas = llamar { api.stockPorProducto(productoId.toLong()) }
        db.withTransaction {
            stockDao.guardarTodos(filas.map { it.aStock() })
            productoDao.fijarStock(productoId, filas.sumOf { it.cantidad })
        }
    }

    // ---------- Gerencia: tiendas y stock mínimo ----------

    suspend fun crearSucursal(nombre: String, direccion: String) {
        val dto = llamar { api.crearSucursal(SucursalRequest(nombre, direccion)) }
        sucursalDao.guardar(dto.aSucursal(Date()))
    }

    suspend fun cambiarEstadoSucursal(id: Int, activa: Boolean) {
        llamar { api.cambiarEstadoSucursal(id.toLong(), activa) }
        sucursalDao.actualizarActiva(id, activa)
    }

    /** El backend actualiza el producto completo: se mandan sus datos actuales con el nuevo mínimo. */
    suspend fun actualizarMinimo(productoId: Int, minimo: Int) {
        val p = productoDao.buscarPorId(productoId) ?: throw ErrorUsuario("El producto ya no existe")
        val dto = llamar {
            api.actualizarProducto(productoId.toLong(), ProductoRequest(p.nombre, p.codigoBarras, p.categoria, minimo))
        }
        productoDao.guardar(dto.aProducto())
    }
}
