package com.bexai.multitienda.viewmodel.gerencia

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.bexai.multitienda.data.local.AppDatabase
import com.bexai.multitienda.data.local.DemoDataSeeder
import com.bexai.multitienda.data.repository.ConteoRepository
import com.bexai.multitienda.data.repository.RecepcionRepository
import com.bexai.multitienda.data.repository.ReposicionRepository
import com.bexai.multitienda.data.repository.InventarioRepository
import com.bexai.multitienda.data.repository.intentar
import com.bexai.multitienda.model.IncidenciaCaja
import com.bexai.multitienda.model.Movimiento
import com.bexai.multitienda.model.Producto
import com.bexai.multitienda.model.StockSucursal
import com.bexai.multitienda.model.Sucursal
import com.bexai.multitienda.model.TipoMovimiento
import com.bexai.multitienda.util.Fechas
import com.bexai.multitienda.viewmodel.comun.manejadorErrores
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

// =====================================================================
// Modelos de estado de las pantallas de Gerencia (alertas, formulario de tienda, panel y stock).
// =====================================================================

/** Origen de una alerta: producto bajo el mínimo, diferencia en un conteo, reposición pedida o caja con problemas. */
enum class TipoAlerta { MINIMO, DESCALCE, REPOSICION, CAJA }

/** Alerta que ve Gerencia. [clave] la identifica para marcarla como revisada. */
data class AlertaItem(
    val clave: String,
    val tipo: TipoAlerta,
    val titulo: String,
    val detalle: String,
    val hora: Long?,
    val productoId: Int,
    val sucursalId: Int,
    val critica: Boolean,
    val revisada: Boolean,
    val nota: String? = null,
    val cantidad: Int = 0     // cantidad sugerida o pedida, para crear el despacho
)

/** Estado del formulario de nueva sucursal, con el error de cada campo. */
data class FormularioTienda(
    val nombre: String = "",
    val direccion: String = "",
    val nombreError: String? = null,
    val direccionError: String? = null
)

/** Stock total de una sucursal (para las barras del Panel). */
data class UbicacionStock(val sucursal: Sucursal, val total: Int)

/** Estado del Panel: período elegido y totales ya calculados. [desde] es el inicio del período. */
data class PanelUiState(
    val periodo: String = "Hoy",          // Hoy, 7 días o 30 días
    val desde: Long = 0L,
    val stockTotal: Int = 0,
    val cantidadTiendas: Int = 0,
    val alertasActivas: Int = 0,
    val alertasCriticas: Int = 0,
    val movimientosPeriodo: Int = 0,
    val entradasPeriodo: Int = 0,
    val salidasPeriodo: Int = 0,
    val ubicaciones: List<UbicacionStock> = emptyList(),
    val maximoUbicacion: Int = 1          // para escalar las barras de stock por ubicación
)

/**
 * Estado del Stock global: filtro, productos visibles y conteo de cada filtro. El texto del
 * buscador va aparte en GerenciaViewModel.queryStock (el campo de texto lo necesita al instante).
 */
data class StockGlobalUiState(
    val filtro: String = "Todos",         // Todos, Quiebre, Bajo stock o Normal
    val productos: List<Producto> = emptyList(),
    val visibles: List<Producto> = emptyList(),
    val stocks: List<StockSucursal> = emptyList(),
    val tiendas: List<Sucursal> = emptyList(),
    val quiebre: Int = 0,
    val bajo: Int = 0,
    val normal: Int = 0
) {
    val totalUnidades: Int get() = productos.sumOf { it.stock }
}

/** Estado de Alertas: pestaña, chip de tipo, alertas visibles y los conteos de pestañas y chips. */
data class AlertasUiState(
    val verRevisadas: Boolean = false,
    val tipo: TipoAlerta? = null,
    val activas: Int = 0,
    val revisadas: Int = 0,
    val porTipo: Map<TipoAlerta, Int> = emptyMap(),   // conteo por tipo dentro de la pestaña actual
    val visibles: List<AlertaItem> = emptyList()
)

/** Stock de un producto en cada sucursal (en el orden de [tiendas]); 0 si no hay registro. */
internal fun stockPorSucursal(
    producto: Producto,
    stocks: List<StockSucursal>,
    tiendas: List<Sucursal>
): List<Int> = tiendas.map { t ->
    stocks.firstOrNull { it.productoId == producto.id && it.sucursalId == t.id }?.cantidad ?: 0
}

// =====================================================================
// ViewModel
// =====================================================================

/** Cuántos movimientos recientes carga el historial de Gerencia. */
private const val LIMITE_HISTORIAL = 300

/**
 * GerenciaViewModel: estado y acciones de Gerencia (toda la red de sucursales).
 *
 * Bloques: datos base (catálogo, stock por sucursal, tiendas, historial), alertas y su
 * resolución (despachos, reposiciones), estado de las pantallas Panel, Stock global y Alertas
 * (filtros y totales, la vista solo los lee) y la gestión de tiendas con su formulario validado.
 * El Historial tiene su propio GerenciaHistorialViewModel.
 */
class GerenciaViewModel(app: Application) : AndroidViewModel(app) {

    // ---------- Dependencias ----------

    private val db = AppDatabase.obtener(app)
    private val errores = manejadorErrores("GerenciaViewModel")
    private val inventario = InventarioRepository(db)
    private val recepciones = RecepcionRepository(db)
    private val reposiciones = ReposicionRepository(db)

    init {
        viewModelScope.launch(errores) {
            // Sin conexión: datos de prueba. Con sesión: inventario completo desde el backend
            DemoDataSeeder.sembrar(db)
            intentar { inventario.sincronizar() }
            // Conteos con diferencias, para las alertas de descalce
            intentar { ConteoRepository(db).sincronizarDescalces() }
            // Cajas por recibir (alertas de mínimo) y cajas con problemas ya revisadas
            intentar { recepciones.sincronizarDespachos(null) }
            intentar { recepciones.sincronizarIncidencias() }
            // Reposiciones de todas las sucursales y alertas ya revisadas
            intentar { reposiciones.sincronizar(null) }
            intentar { reposiciones.sincronizarAlertas() }
        }
    }

    // ---------- Datos base observados desde Room ----------

    // Catálogo de Productos y métricas
    val productos: StateFlow<List<Producto>> = db.productoDao().listar()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    // Stock de cada producto en cada sucursal (Producto.stock es el total)
    val stockSucursal: StateFlow<List<StockSucursal>> = db.stockSucursalDao().listarTodos()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    // Incidencias de cajas (faltan, sobran o dañados) con la decisión del encargado
    val incidenciasCajas: StateFlow<List<IncidenciaCaja>> = db.recepcionDao().incidencias()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    // Tiendas / Sucursales
    val tiendas: StateFlow<List<Sucursal>> = db.sucursalDao().listar()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    // Historial de Movimientos de Auditoría
    val historialMovimientos: StateFlow<List<Movimiento>> = db.movimientoDao().listarHistorial(LIMITE_HISTORIAL)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    // ---------- Alertas (mínimo, descalce, reposición y caja) ----------
    // La construcción de cada alerta vive en AlertasGerencia.kt (funciones puras, fáciles de probar).

    private val alertasBase = combine(
        productos, stockSucursal, tiendas,
        db.reposicionDao().todas(), db.conteoDao().descalces()
    ) { prods, stocks, tds, reps, descalces ->
        construirAlertasBase(prods, stocks, tds, reps, descalces)
    }

    val alertas: StateFlow<List<AlertaItem>> = combine(
        combine(alertasBase, incidenciasCajas, tiendas) { base, cajas, tds -> base + alertasDeCajas(cajas, tds) },
        db.alertaRevisadaDao().todas(), historialMovimientos, db.despachoDao().pendientes()
    ) { lista, marcas, historial, pendientes ->
        completarAlertas(lista, marcas, historial, pendientes)
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    // ---------- Pantalla Alertas: pestaña, chip de tipo y conteos ----------

    private val _verRevisadas = MutableStateFlow(false)
    private val _tipoAlerta = MutableStateFlow<TipoAlerta?>(null)

    val alertasUi: StateFlow<AlertasUiState> = combine(alertas, _verRevisadas, _tipoAlerta) { lista, verRevisadas, tipo ->
        val (revisadas, activas) = lista.partition { it.revisada }
        val base = if (verRevisadas) revisadas else activas
        AlertasUiState(
            verRevisadas = verRevisadas,
            tipo = tipo,
            activas = activas.size,
            revisadas = revisadas.size,
            porTipo = base.groupingBy { it.tipo }.eachCount(),
            visibles = base.filter { tipo == null || it.tipo == tipo }
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), AlertasUiState())

    /** Cambia entre la pestaña Activas (false) y Revisadas (true). */
    fun onPestanaAlertasChange(verRevisadas: Boolean) { _verRevisadas.value = verRevisadas }

    /** Toca un chip de tipo: lo activa, o lo quita si ya estaba activo. */
    fun onTipoAlertaClick(tipo: TipoAlerta) {
        _tipoAlerta.update { if (it == tipo) null else tipo }
    }

    // ---------- Acciones sobre alertas ----------

    /** Resuelve una alerta (mínimo, descalce o caja) dejando una nota opcional. */
    fun marcarAlertaRevisada(alerta: AlertaItem, nota: String = "") {
        viewModelScope.launch(errores) {
            reposiciones.marcarAlerta(alerta.clave, nota)
        }
    }

    /** Crea en el backend un despacho (caja a recibir) con un producto y devuelve su código DSP-NNNN. */
    private suspend fun nuevoDespacho(productoId: Int, sucursalId: Int, cantidad: Int, proveedor: String): String =
        recepciones.crearDespacho(productoId, sucursalId, cantidad, proveedor)

    /** Aprueba una reposición: genera el despacho que el operador recibirá en esa sucursal. */
    fun aprobarReposicion(alerta: AlertaItem, cantidad: Int, proveedor: String, onListo: (String) -> Unit) {
        val id = alerta.clave.removePrefix("REP:").toIntOrNull() ?: return
        if (cantidad < 1) return
        viewModelScope.launch(errores) {
            // El backend aprueba y crea el despacho en una sola transacción
            val codigo = reposiciones.aprobar(id, cantidad, proveedor)
            onListo(codigo)
        }
    }

    /** Rechaza una reposición con un motivo, que el encargado verá en sus Alertas. */
    fun rechazarReposicion(alerta: AlertaItem, motivo: String) {
        val id = alerta.clave.removePrefix("REP:").toIntOrNull() ?: return
        if (motivo.isBlank()) return
        viewModelScope.launch(errores) { reposiciones.rechazar(id, motivo) }
    }

    /** Crea un despacho desde una alerta de mínimo y la deja resuelta con el código en la nota. */
    fun crearDespachoDesdeAlerta(alerta: AlertaItem, cantidad: Int, proveedor: String, onListo: (String) -> Unit) {
        if (cantidad < 1) return
        viewModelScope.launch(errores) {
            val codigo = nuevoDespacho(alerta.productoId, alerta.sucursalId, cantidad, proveedor)
            reposiciones.marcarAlerta(alerta.clave, "Despacho $codigo · $cantidad uds")
            onListo(codigo)
        }
    }

    // ---------- Panel: stock total por sucursal ----------

    val stockPorUbicacion: StateFlow<List<UbicacionStock>> = combine(tiendas, stockSucursal) { tds, stocks ->
        // Se suma una sola vez por sucursal en vez de filtrar la lista completa por cada tienda
        val totalPorSucursal = stocks.groupBy { it.sucursalId }.mapValues { (_, filas) -> filas.sumOf { it.cantidad } }
        tds.map { t -> UbicacionStock(t, totalPorSucursal[t.id] ?: 0) }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    // ---------- Pantalla Panel: período y totales ----------

    private val _periodo = MutableStateFlow("Hoy")

    val panelUi: StateFlow<PanelUiState> = combine(
        combine(productos, tiendas, stockPorUbicacion) { prods, tds, ubic -> Triple(prods, tds, ubic) },
        alertas, historialMovimientos, _periodo
    ) { (prods, tds, ubicaciones), lista, historial, periodo ->
        val desde = when (periodo) {
            "Hoy" -> Fechas.inicioDelDia(0)
            "7 días" -> Fechas.inicioDelDia(6)
            else -> Fechas.inicioDelDia(29)
        }
        val movimientos = historial.filter { it.fechaHora >= desde }
        val activas = lista.filter { !it.revisada }
        PanelUiState(
            periodo = periodo,
            desde = desde,
            stockTotal = prods.sumOf { it.stock },
            cantidadTiendas = tds.size,
            alertasActivas = activas.size,
            alertasCriticas = activas.count { it.critica },
            movimientosPeriodo = movimientos.size,
            entradasPeriodo = movimientos.count { it.tipo == TipoMovimiento.ENTRADA },
            salidasPeriodo = movimientos.count { it.tipo == TipoMovimiento.SALIDA },
            ubicaciones = ubicaciones,
            maximoUbicacion = (ubicaciones.maxOfOrNull { it.total } ?: 1).coerceAtLeast(1)
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), PanelUiState())

    /** "Hoy", "7 días" o "30 días". */
    fun onPeriodoChange(periodo: String) { _periodo.value = periodo }

    // ---------- Pantalla Stock global: búsqueda, filtro y conteos ----------

    private val _queryStock = MutableStateFlow("")

    /**
     * Texto del buscador, expuesto directo (sin pasar por combine): el campo de texto necesita
     * su valor al instante para no perder letras ni mover el cursor al escribir rápido.
     */
    val queryStock: StateFlow<String> = _queryStock.asStateFlow()
    private val _filtroStock = MutableStateFlow("Todos")

    val stockGlobalUi: StateFlow<StockGlobalUiState> = combine(
        productos, stockSucursal, tiendas, _queryStock, _filtroStock
    ) { prods, stocks, tds, query, filtro ->
        // Sucursales bajo el mínimo de cada producto (se calcula una vez por producto)
        val bajoPorProducto = prods.associate { p -> p.id to stockPorSucursal(p, stocks, tds).count { it < p.stockMinimo } }
        fun sucursalesBajo(p: Producto) = bajoPorProducto[p.id] ?: 0
        StockGlobalUiState(
            filtro = filtro,
            productos = prods,
            visibles = prods.filter { p ->
                val coincide = query.isBlank() ||
                    p.nombre.contains(query, ignoreCase = true) ||
                    p.codigoBarras.contains(query) ||
                    p.categoria.contains(query, ignoreCase = true)
                val estado = when (filtro) {
                    "Quiebre" -> p.stock <= 0
                    "Bajo stock" -> p.stock > 0 && sucursalesBajo(p) > 0
                    "Normal" -> sucursalesBajo(p) == 0
                    else -> true
                }
                coincide && estado
            },
            stocks = stocks,
            tiendas = tds,
            quiebre = prods.count { it.stock <= 0 },
            bajo = prods.count { it.stock > 0 && sucursalesBajo(it) > 0 },
            normal = prods.count { sucursalesBajo(it) == 0 }
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), StockGlobalUiState())

    fun onQueryStockChange(query: String) { _queryStock.value = query }

    /** Toca un chip de filtro: "Todos" siempre lo activa; los demás se activan o se quitan. */
    fun onFiltroStockClick(filtro: String) {
        _filtroStock.update { actual -> if (filtro == "Todos" || actual != filtro) filtro else "Todos" }
    }

    // ---------- Stock mínimo de un producto ----------

    fun actualizarMinimo(productoId: Int, minimo: Int, onListo: () -> Unit) {
        if (minimo < 0) return
        viewModelScope.launch(errores) {
            inventario.actualizarMinimo(productoId, minimo)   // PUT /api/productos/{id}
            onListo()
        }
    }

    // ---------- Gestión de tiendas ----------

    fun cambiarEstadoTienda(id: Int, nuevaActiva: Boolean) {
        viewModelScope.launch(errores) {
            inventario.cambiarEstadoSucursal(id, nuevaActiva)   // PATCH /api/sucursales/{id}/estado
        }
    }

    // Formulario "Registrar nueva sucursal": la pantalla solo muestra este estado, la validación vive aquí
    private val _formTienda = MutableStateFlow(FormularioTienda())
    val formTienda: StateFlow<FormularioTienda> = _formTienda.asStateFlow()

    fun onNombreTiendaChange(nombre: String) {
        _formTienda.update { it.copy(nombre = nombre, nombreError = null) }
    }

    fun onDireccionTiendaChange(direccion: String) {
        _formTienda.update { it.copy(direccion = direccion, direccionError = null) }
    }

    fun limpiarFormTienda() {
        _formTienda.value = FormularioTienda()
    }

    fun agregarTienda(onExito: () -> Unit) {
        val form = _formTienda.value
        val nombre = form.nombre.trim()
        val direccion = form.direccion.trim()
        val nombreError = when {
            nombre.length < 3 -> "El nombre debe tener al menos 3 caracteres"
            nombre.length > 40 -> "El nombre no puede superar los 40 caracteres"
            tiendas.value.any { it.nombre.equals(nombre, ignoreCase = true) } -> "Ya existe una sucursal con ese nombre"
            else -> null
        }
        val direccionError = when {
            direccion.length < 5 -> "La dirección debe tener al menos 5 caracteres"
            direccion.length > 100 -> "La dirección no puede superar los 100 caracteres"
            else -> null
        }
        _formTienda.update { it.copy(nombreError = nombreError, direccionError = direccionError) }
        if (nombreError != null || direccionError != null) return

        viewModelScope.launch(errores) {
            inventario.crearSucursal(nombre, direccion)   // POST /api/sucursales
            _formTienda.value = FormularioTienda()
            onExito()
        }
    }
}
