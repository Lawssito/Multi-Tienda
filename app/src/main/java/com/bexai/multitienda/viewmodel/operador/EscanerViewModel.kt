package com.bexai.multitienda.viewmodel.operador

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.bexai.multitienda.data.local.AppDatabase
import com.bexai.multitienda.data.local.DemoDataSeeder
import com.bexai.multitienda.data.repository.ConteoRepository
import com.bexai.multitienda.data.repository.ExistenciasRepository
import com.bexai.multitienda.data.repository.InventarioRepository
import com.bexai.multitienda.data.repository.intentar
import com.bexai.multitienda.data.repository.RecepcionRepository
import com.bexai.multitienda.data.sesion.SesionSucursal
import com.bexai.multitienda.model.ConteoDetalle
import com.bexai.multitienda.model.TipoMovimiento
import com.bexai.multitienda.viewmodel.comun.manejadorErrores
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

/** Los QR de las cajas (despachos) empiezan con este prefijo, por ejemplo "DSP-0042". */
private const val PREFIJO_DESPACHO = "DSP-"

/**
 * EscanerViewModel: lógica de la pantalla Escáner del operador.
 *
 * Una misma pantalla atiende cuatro modos, y cada código leído se envía al modo activo:
 * - Entrada / Salida: cada lectura mueve 1 unidad del stock de la sucursal.
 * - Ajuste: abre la hoja para escribir el total real y el motivo.
 * - Conteo: suma a la lista del conteo en curso, sin tocar el stock.
 * - Recepción de caja: suma lo recibido de la caja, sin tocar el stock hasta enviarla.
 * Además resuelve el "Código manual" y detecta el QR de una caja en Entrada.
 */
class EscanerViewModel(app: Application) : AndroidViewModel(app) {

    // ---------- Dependencias y estado ----------

    private val db = AppDatabase.obtener(app)
    private val sucursalId: Int get() = SesionSucursal.id   // la que eligió el operador
    private val existencias = ExistenciasRepository(db)   // lee el stock de la copia local
    private val inventario = InventarioRepository(db)       // movimientos contra el backend
    private val conteos = ConteoRepository(db)               // conteo masivo contra el backend
    private val candado = Mutex()
    private val recepcionRepo = RecepcionRepository(db)

    private val _uiState = MutableStateFlow(EscanerUiState())
    val uiState: StateFlow<EscanerUiState> = _uiState.asStateFlow()

    // Si falla una operación con la base, se muestra el aviso en el panel en vez de cerrar la app
    private val errores = manejadorErrores("EscanerViewModel") { avisar(it) }

    init {
        viewModelScope.launch(errores) {
            // Sin conexión: catálogo de prueba. Con sesión: productos y stock al día desde el backend
            DemoDataSeeder.sembrar(db)
            intentar { inventario.sincronizarCatalogo() }
            // Cajas por recibir en la sucursal del operador
            intentar { recepcionRepo.sincronizarDespachos(sucursalId) }
        }
    }

    // ---------- Código manual: escribir el código en vez de escanearlo ----------

    fun abrirManual() = _uiState.update { it.copy(manualAbierto = true, errorManual = null) }

    fun cerrarManual() = _uiState.update { it.copy(manualAbierto = false, errorManual = null) }

    fun limpiarErrorManual() = _uiState.update { it.copy(errorManual = null) }

    /**
     * Si el producto no existe, el error queda en el campo y la hoja sigue abierta.
     * Si existe, se cierra la hoja y el código se procesa igual que uno escaneado.
     */
    fun buscarCodigoManual(codigo: String, tipo: TipoMovimiento, esConteo: Boolean, recepcionId: Int = 0, soloCaja: Boolean = false) {
        viewModelScope.launch(errores) {
            // En Entrada (fuera de una recepción) también se acepta el código de un despacho
            val esDespacho = recepcionId == 0 && !esConteo && tipo == TipoMovimiento.ENTRADA &&
                recepcionRepo.buscarDespacho(codigo, PREFIJO_DESPACHO) != null
            if (!esDespacho && soloCaja) {
                _uiState.update { it.copy(errorManual = "No existe una caja con ese código") }
                return@launch
            }
            if (!esDespacho && db.productoDao().buscarPorCodigo(codigo) == null) {
                _uiState.update {
                    it.copy(
                        errorManual = if (codigo.trim().startsWith(PREFIJO_DESPACHO, ignoreCase = true)) {
                            "No existe una caja con ese código"
                        } else {
                            "No existe un producto con ese código"
                        }
                    )
                }
                return@launch
            }
            _uiState.update { it.copy(manualAbierto = false, errorManual = null) }
            procesarCodigo(codigo, tipo, esConteo, recepcionId, soloCaja)
        }
    }

    // ---------- Entrada por caja: el QR de un despacho abre "Caja detectada" ----------

    fun cerrarCaja() = _uiState.update { it.copy(caja = null) }

    private suspend fun detectarCaja(codigo: String): Boolean {
        // Busca la caja en Room y, si no está, en el backend
        val despacho = recepcionRepo.buscarDespacho(codigo, PREFIJO_DESPACHO)
        if (despacho == null) {
            // Un código con forma de despacho que no existe es un QR desconocido
            if (codigo.trim().startsWith(PREFIJO_DESPACHO, ignoreCase = true)) {
                avisar("QR de caja desconocido: ${codigo.trim()}")
                return true
            }
            return false
        }
        val resumen = db.despachoDao().resumen(despacho.id)
        _uiState.update {
            it.copy(
                mensaje = null,
                caja = CajaDetectada(
                    despachoId = despacho.id,
                    codigo = despacho.codigo,
                    proveedor = despacho.proveedor,
                    guia = despacho.guia,
                    productos = resumen.productos,
                    unidades = resumen.unidades
                )
            )
        }
        return true
    }

    // ---------- Recepción de caja: cada lectura suma 1 recibida, NO toca el stock ----------

    private fun recibirProducto(codigo: String, recepcionId: Int) {
        // De a una lectura: cada escaneo espera la respuesta del backend antes del siguiente
        viewModelScope.launch(errores) { candado.withLock { recibirCodigo(codigo, recepcionId) } }
    }

    private suspend fun recibirCodigo(codigo: String, recepcionId: Int) {
        val producto = db.productoDao().buscarPorCodigo(codigo)
        if (producto == null) {
            avisar("Producto no encontrado: $codigo")
            return
        }
        // POST al backend: suma 1 recibida (si la recepción ya se envió, responde con un aviso)
        val lectura = recepcionRepo.recibir(recepcionId, producto)
        val linea = lectura.linea
        // Una "tanda" son las lecturas seguidas del mismo producto. Descartar deshace solo la tanda.
        val anterior = _uiState.value.ultima
        val base = if (anterior != null && anterior.detalleRecepcion != null && anterior.productoId == producto.id) {
            anterior.baseConteo
        } else {
            linea.recibido - 1
        }
        _uiState.update {
            it.copy(
                lecturas = it.lecturas + 1,
                ultima = UltimaLectura(
                    productoId = producto.id,
                    nombre = producto.nombre,
                    tipo = TipoMovimiento.ENTRADA,
                    cantidad = linea.recibido,
                    stockAntes = linea.esperado,   // en recepción, "antes" = lo esperado
                    stockDespues = linea.recibido,
                    movimientoId = 0,
                    baseConteo = base,
                    recepcionId = recepcionId,
                    detalleRecepcion = textoRecepcion(linea.recibido, linea.esperado)
                ),
                mensaje = if (lectura.noEsperado) "${producto.nombre} no venía en esta caja" else null
            )
        }
    }

    private fun textoRecepcion(recibido: Int, esperado: Int) =
        if (esperado == 0) "Fuera del despacho · cuenta como sobrante" else "Recibidas $recibido de $esperado"

    private suspend fun guardarRecepcion(hoja: HojaCantidad, recibido: Int) {
        // PUT al backend (si la recepción ya se envió, responde con un aviso que se muestra en el panel)
        recepcionRepo.fijarRecibido(hoja.recepcionId, hoja.productoId, recibido)
        _uiState.update {
            it.copy(
                ultima = it.ultima?.copy(
                    cantidad = recibido,
                    stockDespues = recibido,
                    detalleRecepcion = textoRecepcion(recibido, hoja.stockBase)
                ),
                hoja = null
            )
        }
    }

    private suspend fun descartarRecepcion(hoja: HojaCantidad) {
        recepcionRepo.fijarRecibido(hoja.recepcionId, hoja.productoId, hoja.baseConteo)
        _uiState.update {
            it.copy(
                lecturas = (it.lecturas - (hoja.cantidadInicial - hoja.baseConteo).coerceAtLeast(0)).coerceAtLeast(0),
                ultima = null,
                hoja = null
            )
        }
    }

    // ---------- Entrada / Salida / Ajuste: punto de entrada de cada código leído ----------

    /**
     * Recibe cada código (de la cámara o del Código manual) y lo envía al modo activo.
     * Con una hoja abierta no se procesan lecturas, para no mover stock por accidente.
     */
    fun procesarCodigo(codigo: String, tipo: TipoMovimiento, esConteo: Boolean, recepcionId: Int = 0, soloCaja: Boolean = false) {
        if (_uiState.value.hoja != null || _uiState.value.caja != null) return   // con una hoja abierta no se leen códigos
        if (recepcionId > 0) {
            recibirProducto(codigo, recepcionId)
            return
        }
        if (esConteo) {
            contarProducto(codigo)
            return
        }

        // Las lecturas se procesan de a una: cada una espera la respuesta del backend
        // antes de la siguiente, así dos escaneos rápidos no se pisan la cantidad
        viewModelScope.launch(errores) {
            candado.withLock { moverStock(codigo, tipo, soloCaja) }
        }
    }

    /** Entrada / Salida / Ajuste de un código leído (fuera de conteo y recepción). */
    private suspend fun moverStock(codigo: String, tipo: TipoMovimiento, soloCaja: Boolean) {
        if (tipo == TipoMovimiento.ENTRADA && detectarCaja(codigo)) return
        if (soloCaja) {
            avisar("Modo Caja: escanea el QR de la caja (${PREFIJO_DESPACHO}0042)")
            return
        }

        val producto = db.productoDao().buscarPorCodigo(codigo)
        if (producto == null) {
            avisar("Producto no encontrado: $codigo")
            return
        }

        // Stock de ESTA sucursal (el total global vive en Producto.stock)
        val stockSucursal = existencias.cantidad(producto.id, sucursalId)

        // Ajuste: se abre la hoja para escribir el total real y el motivo
        if (tipo == TipoMovimiento.AJUSTE) {
            _uiState.update {
                it.copy(
                    mensaje = null,
                    hoja = HojaCantidad(
                        esAjuste = true,
                        productoId = producto.id,
                        nombre = producto.nombre,
                        tipo = tipo,
                        stockBase = stockSucursal,
                        cantidadInicial = stockSucursal
                    )
                )
            }
            return
        }

        // Entrada / Salida: cada lectura mueve 1 unidad
        val delta = if (tipo == TipoMovimiento.ENTRADA) 1 else -1
        if (stockSucursal + delta < 0) {
            avisar("Sin stock de ${producto.nombre}")
            return
        }

        val previa = _uiState.value.ultima
        val ultima = if (previa != null && previa.productoId == producto.id && previa.tipo == tipo) {
            // Mismo producto: se corrige la cantidad del movimiento que ya existe (PUT al backend)
            val cantidad = previa.cantidad + 1
            val guardado = inventario.corregirMovimiento(previa.movimientoId, cantidad)
            previa.copy(cantidad = cantidad, stockDespues = guardado.stockPosterior)
        } else {
            // Producto nuevo: se registra un movimiento de 1 unidad (POST al backend)
            val guardado = inventario.registrarMovimiento(producto.id, sucursalId, tipo, 1)
            UltimaLectura(
                productoId = producto.id,
                nombre = producto.nombre,
                tipo = tipo,
                cantidad = 1,
                stockAntes = stockSucursal,
                stockDespues = guardado.stockPosterior,
                movimientoId = guardado.id
            )
        }

        _uiState.update {
            it.copy(lecturas = it.lecturas + 1, ultima = ultima, mensaje = null)
        }
    }

    // ---------- Hoja inferior "Cambiar cantidad" / "Ajuste" ----------

    /** Al tocar la tarjeta: abre la hoja para editar lo último escaneado. */
    fun abrirHojaCantidad() {
        val ultima = _uiState.value.ultima ?: return
        _uiState.update {
            it.copy(
                hoja = HojaCantidad(
                    esAjuste = ultima.tipo == TipoMovimiento.AJUSTE && !ultima.esConteo,
                    productoId = ultima.productoId,
                    nombre = ultima.nombre,
                    tipo = ultima.tipo,
                    stockBase = ultima.stockAntes,
                    cantidadInicial = ultima.cantidad,
                    motivoInicial = ultima.motivo ?: "",
                    movimientoId = ultima.movimientoId,
                    esConteo = ultima.esConteo,
                    baseConteo = ultima.baseConteo,
                    esRecepcion = ultima.detalleRecepcion != null,
                    recepcionId = ultima.recepcionId
                )
            )
        }
    }

    fun cerrarHoja() = _uiState.update { it.copy(hoja = null) }

    fun guardarHoja(cantidad: Int, motivo: String) {
        val hoja = _uiState.value.hoja ?: return
        viewModelScope.launch(errores) {
            when {
                hoja.esRecepcion -> guardarRecepcion(hoja, cantidad)
                hoja.esConteo -> guardarConteo(hoja, cantidad)
                hoja.esAjuste -> guardarAjuste(hoja, cantidad, motivo.trim())
                else -> guardarCambioCantidad(hoja, cantidad)
            }
        }
    }

    /**
     * Botón "Descartar" de la hoja: deshace lo escaneado.
     * Borra el movimiento (si ya existía) y devuelve el stock al valor de antes.
     */
    fun descartarHoja() {
        val hoja = _uiState.value.hoja ?: return
        viewModelScope.launch(errores) {
            if (hoja.esRecepcion) {
                descartarRecepcion(hoja)
                return@launch
            }
            if (hoja.esConteo) {
                descartarLineaConteo(hoja)
                return@launch
            }
            val movimientoId = hoja.movimientoId
            if (movimientoId != null) {
                // DELETE al backend: revierte el efecto del movimiento en el stock
                inventario.eliminarMovimiento(movimientoId, hoja.productoId)
            }
            _uiState.update {
                // Entrada/Salida suman 1 lectura por escaneo; un ajuste guardado cuenta 1
                val quitar = when {
                    movimientoId == null -> 0
                    hoja.esAjuste -> 1
                    else -> it.ultima?.cantidad ?: 0
                }
                it.copy(
                    lecturas = (it.lecturas - quitar).coerceAtLeast(0),
                    ultima = if (movimientoId != null) null else it.ultima,
                    hoja = null
                )
            }
        }
    }

    // ---------- Conteo: suma a la lista del conteo en curso, NO toca el stock ----------

    private fun contarProducto(codigo: String) {
        // De a una lectura: cada escaneo espera la respuesta del backend antes del siguiente
        viewModelScope.launch(errores) { candado.withLock { contarCodigo(codigo) } }
    }

    private suspend fun contarCodigo(codigo: String) {
        val producto = db.productoDao().buscarPorCodigo(codigo)
        if (producto == null) {
            avisar("Producto no encontrado: $codigo")
            return
        }
        val conteoDao = db.conteoDao()
        val conteo = conteoDao.enCurso(sucursalId)
        if (conteo == null) {
            avisar("No hay un conteo en curso. Vuelve e inicia el conteo.")
            return
        }

        // El stock del sistema se congeló al iniciar el conteo. Un producto creado después
        // no está en el conteo: el backend responde con un aviso que se muestra en el panel.
        val previo = conteoDao.buscarDetalle(conteo.id, producto.id)
        // Si la línea está marcada para recontar, el primer escaneo reemplaza el valor anterior
        val recontando = previo?.actualizado == ConteoDetalle.RECONTAR
        val contado = (if (recontando) 0 else previo?.contado ?: 0) + 1
        val sistema = previo?.sistema ?: existencias.cantidad(producto.id, sucursalId)
        // Una "tanda" son las lecturas seguidas del mismo producto. Descartar deshace solo la tanda.
        val anterior = _uiState.value.ultima
        val base = if (anterior != null && anterior.esConteo && anterior.productoId == producto.id) {
            anterior.baseConteo
        } else {
            previo?.contado ?: 0
        }
        // PUT al backend; la línea guardada vuelve a Room y la lista del conteo se actualiza
        conteos.contar(conteo.id, producto.id, contado)

        _uiState.update {
            it.copy(
                lecturas = it.lecturas + 1,
                ultima = UltimaLectura(
                    productoId = producto.id,
                    nombre = producto.nombre,
                    tipo = TipoMovimiento.AJUSTE,
                    cantidad = contado,
                    stockAntes = sistema,
                    stockDespues = contado,
                    movimientoId = 0,
                    esConteo = true,
                    baseConteo = base
                ),
                mensaje = null
            )
        }
    }

    private suspend fun guardarConteo(hoja: HojaCantidad, contado: Int) {
        if (contado < 0) return
        val conteoDao = db.conteoDao()
        val conteo = conteoDao.enCurso(sucursalId) ?: return
        conteos.contar(conteo.id, hoja.productoId, contado)
        _uiState.update {
            it.copy(
                ultima = it.ultima?.copy(cantidad = contado, stockDespues = contado),
                hoja = null
            )
        }
    }

    private suspend fun descartarLineaConteo(hoja: HojaCantidad) {
        val conteoDao = db.conteoDao()
        val conteo = conteoDao.enCurso(sucursalId)
        if (conteo != null) {
            // Si ya estaba contado antes de esta tanda vuelve a ese valor; si no, queda "sin contar"
            conteos.contar(conteo.id, hoja.productoId, hoja.baseConteo.takeIf { it > 0 })
        }
        _uiState.update {
            it.copy(
                lecturas = (it.lecturas - (hoja.cantidadInicial - hoja.baseConteo).coerceAtLeast(0)).coerceAtLeast(0),
                ultima = null,
                hoja = null
            )
        }
    }

    private suspend fun guardarCambioCantidad(hoja: HojaCantidad, cantidad: Int) {
        val movimientoId = hoja.movimientoId ?: return
        val signo = if (hoja.tipo == TipoMovimiento.ENTRADA) 1 else -1
        val stockNuevo = hoja.stockBase + signo * cantidad
        if (cantidad < 1 || stockNuevo < 0) return

        val guardado = inventario.corregirMovimiento(movimientoId, cantidad)
        _uiState.update {
            it.copy(
                ultima = it.ultima?.copy(cantidad = cantidad, stockDespues = guardado.stockPosterior),
                hoja = null
            )
        }
    }

    private suspend fun guardarAjuste(hoja: HojaCantidad, total: Int, motivo: String) {
        if (total < 0 || motivo.isEmpty() || motivo.length > 120) return

        // El ajuste guarda la nueva cantidad total; el backend calcula la diferencia con el stock
        val movimientoId = if (hoja.movimientoId == null) {
            inventario.registrarMovimiento(hoja.productoId, sucursalId, TipoMovimiento.AJUSTE, total, motivo).id
        } else {
            inventario.corregirMovimiento(hoja.movimientoId, total, motivo).id
        }
        _uiState.update {
            it.copy(
                lecturas = if (hoja.movimientoId == null) it.lecturas + 1 else it.lecturas,
                ultima = UltimaLectura(
                    productoId = hoja.productoId,
                    nombre = hoja.nombre,
                    tipo = TipoMovimiento.AJUSTE,
                    cantidad = total,
                    stockAntes = hoja.stockBase,
                    stockDespues = total,
                    movimientoId = movimientoId,
                    motivo = motivo
                ),
                hoja = null
            )
        }
    }

    // ---------- Mensajes del panel ----------

    /** Al cambiar el tipo en el chip, lo último escaneado deja de aplicar. */
    fun reiniciarUltima() = _uiState.update { it.copy(ultima = null, mensaje = null, hoja = null) }

    fun avisarSinCodigo() = avisar("No se encontró código, intenta de nuevo")

    fun limpiarMensaje() = _uiState.update { it.copy(mensaje = null) }

    private fun avisar(texto: String) = _uiState.update { it.copy(mensaje = texto) }
}
