package com.bexai.multitienda.viewmodel.gerencia

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.bexai.multitienda.data.local.AppDatabase
import com.bexai.multitienda.data.local.DemoDataSeeder
import com.bexai.multitienda.data.repository.InventarioRepository
import com.bexai.multitienda.data.repository.RecepcionRepository
import com.bexai.multitienda.data.repository.intentar
import com.bexai.multitienda.data.sesion.HistorialFiltro
import com.bexai.multitienda.model.IncidenciaCaja
import com.bexai.multitienda.model.Movimiento
import com.bexai.multitienda.model.Sucursal
import com.bexai.multitienda.model.TipoMovimiento
import com.bexai.multitienda.util.Fechas
import com.bexai.multitienda.viewmodel.comun.manejadorErrores
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/** Cuántos movimientos recientes carga el historial de Gerencia. */
private const val LIMITE_HISTORIAL = 300

/** Filtros elegidos en el Historial. [fecha]: "Hoy", "7 días", "30 días", "Todo" o "Rango". */
data class FiltrosHistorial(
    val sucursalId: Int? = null,
    val productoId: Int? = null,
    val fecha: String = "Hoy",
    val tipo: String = "Todos",   // Todos, Entrada, Salida, Ajuste o Cajas
    val rangoDesde: Long? = null,
    val rangoHasta: Long? = null
)

/** Estado de la pantalla Historial: filtros, resultados ya filtrados y textos de los filtros. */
data class HistorialUiState(
    val filtros: FiltrosHistorial = FiltrosHistorial(),
    val tiendas: List<Sucursal> = emptyList(),
    val movimientos: List<Movimiento> = emptyList(),
    val incidencias: List<IncidenciaCaja> = emptyList(),
    val nombresSucursal: Map<Int, String> = emptyMap(),
    val nombresProducto: Map<Int, String> = emptyMap(),
    val textoFecha: String = "Hoy",
    val textoTienda: String = "Todas"
) {
    /** El tipo "Cajas" muestra incidencias de cajas en vez de movimientos. */
    val esCajas: Boolean get() = filtros.tipo == "Cajas"
    val total: Int get() = if (esCajas) incidencias.size else movimientos.size

    fun nombreSucursal(id: Int) = nombresSucursal[id] ?: "Sucursal $id"
    fun nombreProducto(id: Int) = nombresProducto[id] ?: "Producto $id"
}

/**
 * GerenciaHistorialViewModel: filtros del Historial de Gerencia (tienda, producto, fecha y tipo)
 * y el filtrado de movimientos e incidencias de cajas. La pantalla solo lee [uiState].
 *
 * También aplica el filtro pendiente de [HistorialFiltro] ("Ver historial" desde Alertas)
 * con [aplicarFiltroPendiente].
 */
class GerenciaHistorialViewModel(app: Application) : AndroidViewModel(app) {

    private val db = AppDatabase.obtener(app)
    private val errores = manejadorErrores("GerenciaHistorialVM")

    private val _filtros = MutableStateFlow(FiltrosHistorial())

    init {
        viewModelScope.launch(errores) {
            // Sin conexión: datos de prueba. Con sesión: inventario al día desde el backend
            DemoDataSeeder.sembrar(db)
            intentar { InventarioRepository(db).sincronizar() }
            intentar { RecepcionRepository(db).sincronizarIncidencias() }
        }
    }

    /**
     * "Ver historial" desde Alertas: deja el Historial filtrado por ese producto y sucursal y
     * limpia el pendiente. La pantalla lo llama al mostrarse (no en el init): así un Historial
     * guardado en segundo plano por la barra inferior no se "come" el filtro de otro destino.
     */
    fun aplicarFiltroPendiente(productoId: Int, sucursalId: Int) {
        _filtros.value = FiltrosHistorial(sucursalId = sucursalId, productoId = productoId, fecha = "Todo", tipo = "Todos")
        HistorialFiltro.pendiente.value = null
    }

    val uiState: StateFlow<HistorialUiState> = combine(
        db.movimientoDao().listarHistorial(LIMITE_HISTORIAL),
        db.recepcionDao().incidencias(),
        db.productoDao().listar(),
        db.sucursalDao().listar(),
        _filtros
    ) { movimientos, incidencias, productos, tiendas, f ->
        val nombresSucursal = tiendas.associate { it.id to it.nombre }
        val desde: Long? = when (f.fecha) {
            "Hoy" -> Fechas.inicioDelDia(0)
            "7 días" -> Fechas.inicioDelDia(6)
            "30 días" -> Fechas.inicioDelDia(29)
            "Rango" -> f.rangoDesde
            else -> null
        }
        val hasta: Long? = if (f.fecha == "Rango") f.rangoHasta?.let { Fechas.finDelDia(it) } else null

        HistorialUiState(
            filtros = f,
            tiendas = tiendas,
            movimientos = movimientos.filter { m ->
                (f.sucursalId == null || m.sucursalId == f.sucursalId) &&
                    (f.productoId == null || m.productoId == f.productoId) &&
                    (desde == null || m.fechaHora >= desde) &&
                    (hasta == null || m.fechaHora <= hasta) &&
                    when (f.tipo) {
                        "Entrada" -> m.tipo == TipoMovimiento.ENTRADA
                        "Salida" -> m.tipo == TipoMovimiento.SALIDA
                        "Ajuste" -> m.tipo == TipoMovimiento.AJUSTE
                        else -> true
                    }
            },
            incidencias = incidencias.filter { i ->
                (f.sucursalId == null || i.sucursalId == f.sucursalId) &&
                    (f.productoId == null || i.productoId == f.productoId) &&
                    (desde == null || (i.fecha ?: 0L) >= desde) &&
                    (hasta == null || (i.fecha ?: 0L) <= hasta)
            },
            nombresSucursal = nombresSucursal,
            nombresProducto = productos.associate { it.id to it.nombre },
            textoFecha = if (f.fecha == "Rango" && f.rangoDesde != null && f.rangoHasta != null)
                "${Fechas.dia(f.rangoDesde)} – ${Fechas.dia(f.rangoHasta)}" else f.fecha,
            textoTienda = f.sucursalId?.let { nombresSucursal[it] ?: "Sucursal $it" } ?: "Todas"
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), HistorialUiState())

    // ---------- Acciones de la pantalla ----------

    /** Tienda elegida; null = todas. */
    fun onTiendaChange(sucursalId: Int?) = _filtros.update { it.copy(sucursalId = sucursalId) }

    /** "Hoy", "7 días", "30 días" o "Todo" (el rango se fija con [onRangoChange]). */
    fun onFechaChange(fecha: String) = _filtros.update { it.copy(fecha = fecha) }

    fun onTipoChange(tipo: String) = _filtros.update { it.copy(tipo = tipo) }

    fun onQuitarProducto() = _filtros.update { it.copy(productoId = null) }

    /** Aplica un rango de fechas (inicio de cada día, en milisegundos). */
    fun onRangoChange(desde: Long, hasta: Long) =
        _filtros.update { it.copy(rangoDesde = desde, rangoHasta = hasta, fecha = "Rango") }
}
