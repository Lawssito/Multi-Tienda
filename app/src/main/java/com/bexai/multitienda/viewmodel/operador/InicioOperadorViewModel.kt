package com.bexai.multitienda.viewmodel.operador

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.bexai.multitienda.data.local.AppDatabase
import com.bexai.multitienda.data.repository.InventarioRepository
import com.bexai.multitienda.data.repository.intentar
import com.bexai.multitienda.data.sesion.SesionSucursal
import com.bexai.multitienda.model.ResumenDia
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import com.bexai.multitienda.util.Fechas

/** Estado de la pantalla Inicio del operador: sucursal, fecha de hoy y resumen del día. */
data class InicioOperadorUiState(
    val sucursal: String = "",
    val fecha: String = "",
    val resumen: ResumenDia = ResumenDia(0, 0, 0, 0)
)

/** InicioOperadorViewModel: resumen de movimientos del día en la sucursal elegida. */
class InicioOperadorViewModel(app: Application) : AndroidViewModel(app) {
    private val db = AppDatabase.obtener(app)

    init {
        // Trae los movimientos del backend: el resumen se calcula sobre la copia de Room
        viewModelScope.launch { intentar { InventarioRepository(db).sincronizarMovimientos() } }
    }

    // Se recalcula si el operador elige otra sucursal
    @OptIn(ExperimentalCoroutinesApi::class)
    val uiState: StateFlow<InicioOperadorUiState> =
        SesionSucursal.actual
            .flatMapLatest { activa ->
                db.movimientoDao().resumenDelDia(activa.id, Fechas.inicioDelDia())
                    .map { resumen ->
                        InicioOperadorUiState(
                            sucursal = activa.nombre,
                            fecha = Fechas.hoyCorto(),
                            resumen = resumen
                        )
                    }
            }
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(5_000),
                initialValue = InicioOperadorUiState()
            )
}