package com.bexai.multitienda.viewmodel.formularios

import androidx.lifecycle.ViewModel
import com.bexai.multitienda.util.Validaciones
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update

/** Estado del formulario de stock mínimo (HojaStockGlobal en GerenciaStockView). */
data class MinimoFormState(val texto: String = "") {
    /** El mínimo ya validado (0 a 9999) o null si el texto no sirve. */
    val minimo: Int? get() = Validaciones.stockMinimo(texto)
    val valido: Boolean get() = minimo != null
}

/** ViewModel del formulario de stock mínimo: valida con [Validaciones]. */
class MinimoFormViewModel : ViewModel() {
    private val _estado = MutableStateFlow(MinimoFormState())
    val estado: StateFlow<MinimoFormState> = _estado.asStateFlow()
    private var apertura: Any? = null

    /** Prepara el formulario cada vez que se abre la hoja ([apertura] es nueva en cada apertura). */
    fun iniciar(apertura: Any, minimoActual: Int) {
        if (this.apertura === apertura) return
        this.apertura = apertura
        _estado.value = MinimoFormState(texto = minimoActual.toString())
    }

    fun onTextoChange(nuevo: String) = _estado.update { it.copy(texto = Validaciones.soloDigitos(nuevo)) }
}
