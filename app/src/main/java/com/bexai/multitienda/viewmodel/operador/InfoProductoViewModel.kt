package com.bexai.multitienda.viewmodel.operador

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.bexai.multitienda.data.dao.ProductoDao
import com.bexai.multitienda.data.local.AppDatabase
import com.bexai.multitienda.data.repository.InfoExterna
import com.bexai.multitienda.data.repository.OpenFoodRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/** Estado de la tarjeta "Datos públicos" (info = null: sin datos o todavía cargando). */
data class InfoProductoUiState(
    val cargando: Boolean = false,
    val info: InfoExterna? = null
)

/**
 * InfoProductoViewModel: busca en la API pública Open Food Facts los datos del producto que se
 * está escaneando. Toma el código de barras desde Room y se lo pasa a [OpenFoodRepository].
 */
class InfoProductoViewModel(
    app: Application,
    private val repository: OpenFoodRepository,
    private val productoDao: ProductoDao
) : AndroidViewModel(app) {
    // Constructor que usa la app: Android lo busca con esta firma al crear el ViewModel
    constructor(app: Application) : this(app, OpenFoodRepository(), AppDatabase.obtener(app).productoDao())

    private val _uiState = MutableStateFlow(InfoProductoUiState())
    val uiState: StateFlow<InfoProductoUiState> = _uiState.asStateFlow()
    private var productoActual: Int? = null

    /** Consulta los datos públicos del producto; no repite la búsqueda si ya es el mismo. */
    fun cargar(productoId: Int) {
        if (productoActual == productoId) return
        productoActual = productoId
        _uiState.value = InfoProductoUiState(cargando = true)
        viewModelScope.launch {
            val codigo = productoDao.buscarPorId(productoId)?.codigoBarras.orEmpty()
            val info = repository.buscar(codigo)
            _uiState.update { it.copy(cargando = false, info = info) }
        }
    }
}
