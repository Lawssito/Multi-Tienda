package com.bexai.multitienda.viewmodel.operador

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.bexai.multitienda.data.local.AppDatabase
import com.bexai.multitienda.data.repository.ConteoRepository
import com.bexai.multitienda.data.sesion.SesionSucursal
import com.bexai.multitienda.model.LineaConteo
import com.bexai.multitienda.viewmodel.comun.manejadorErrores
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlin.math.abs
import com.bexai.multitienda.util.Fechas

/** Estado de las pantallas Conteo y Resumen del conteo (ambas comparten este ViewModel). */
data class ConteoUiState(
    val sucursal: String = "",            // nombre de la sucursal elegida por el operador
    val inicio: String = "",              // hora de inicio, ej. "10:05"
    val total: Int = 0,                   // productos que hay que contar
    val lineas: List<LineaConteo> = emptyList()
) {
    val contados: Int get() = lineas.size
    val sinDiferencia: Int get() = lineas.count { it.diferencia == 0 }
    val conDiferencia: Int get() = lineas.count { it.diferencia != 0 }
    val porcentaje: Int get() = if (total == 0) 0 else contados * 100 / total
    val faltantes: Int get() = lineas.count { it.diferencia < 0 }
    val sobrantes: Int get() = lineas.count { it.diferencia > 0 }
    val sinContar: Int get() = (total - contados).coerceAtLeast(0)
    // Las de mayor diferencia primero
    val conDiferenciaOrdenadas: List<LineaConteo>
        get() = lineas.filter { it.diferencia != 0 }.sortedByDescending { abs(it.diferencia) }
}

/**
 * ConteoViewModel: conteo masivo del operador.
 *
 * Al abrirse le pide al backend el conteo EN_CURSO de la sucursal (o uno nuevo, con el stock
 * congelado) y lo guarda en Room. Las lecturas las hace el Escáner (modo Conteo); aquí solo se observa la
 * lista, se marca "recontar" y se envía al encargado.
 */
class ConteoViewModel(app: Application) : AndroidViewModel(app) {

    // ---------- Dependencias ----------

    private val db = AppDatabase.obtener(app)
    private val dao = db.conteoDao()
    private val repo = ConteoRepository(db)
    private val sucursalId: Int get() = SesionSucursal.id   // la que eligió el operador
    private val errores = manejadorErrores("ConteoViewModel")

    // ---------- Conteo activo ----------

    private val conteoId = MutableStateFlow<Int?>(null)
    private val horaInicio = MutableStateFlow("")

    init {
        // El backend retoma el conteo en curso de la sucursal o crea uno nuevo con el stock
        // congelado. La respuesta (conteo y líneas) queda en Room y la pantalla la observa.
        viewModelScope.launch(errores) {
            val conteo = repo.iniciar(sucursalId)
            horaInicio.value = Fechas.hora(conteo.fechaInicio)
            conteoId.value = conteo.id
        }
    }

    // ---------- Estado observado por la UI ----------

    @OptIn(ExperimentalCoroutinesApi::class)
    val uiState: StateFlow<ConteoUiState> = combine(
        conteoId.flatMapLatest { id ->
            if (id == null) flowOf(emptyList()) else dao.lineas(id)
        },
        conteoId.flatMapLatest { id ->
            if (id == null) flowOf(0) else dao.totalLineas(id)
        },
        horaInicio,
        SesionSucursal.actual
    ) { lineas, total, hora, sucursal ->
        ConteoUiState(sucursal = sucursal.nombre, inicio = hora, total = total, lineas = lineas)
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = ConteoUiState()
    )

    // ---------- Acciones ----------

    /**
     * Recontar: la línea se marca para recontar. Conserva lo contado hasta que se vuelva a
     * escanear; el primer escaneo nuevo reemplaza el valor y empieza otra vez desde 1.
     */
    fun recontar(productoId: Int) {
        viewModelScope.launch(errores) {
            val id = conteoId.value ?: return@launch
            // Conserva lo contado y solo marca la línea para recontar
            val actual = dao.buscarDetalle(id, productoId)
            repo.contar(id, productoId, actual?.contado, recontar = true)
        }
    }

    /**
     * Enviar al encargado: el conteo pasa a ENVIADO. NO cambia el stock;
     * eso ocurre solo cuando el encargado lo aprueba. Devuelve cuántas diferencias tenía.
     */
    fun enviar(alTerminar: (diferencias: Int) -> Unit) {
        viewModelScope.launch(errores) {
            val id = conteoId.value ?: return@launch
            val diferencias = uiState.value.conDiferencia
            repo.enviar(id)
            alTerminar(diferencias)
        }
    }
}
