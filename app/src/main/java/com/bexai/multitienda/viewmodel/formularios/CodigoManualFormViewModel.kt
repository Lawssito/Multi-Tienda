package com.bexai.multitienda.viewmodel.formularios

import androidx.lifecycle.ViewModel
import com.bexai.multitienda.util.Validaciones
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update

/** Estado del formulario de código manual (HojaCodigoManualView). */
data class CodigoManualFormState(
    val texto: String = "",
    val permiteCaja: Boolean = false
) {
    val esCodigoCaja: Boolean get() = Validaciones.esCodigoCaja(texto, permiteCaja)
    val valido: Boolean get() = Validaciones.codigoManualValido(texto, permiteCaja)
}

/**
 * ViewModel del formulario de código manual. Filtra lo que se escribe y decide si el código es
 * válido con [Validaciones]; la vista solo dibuja el estado.
 */
class CodigoManualFormViewModel : ViewModel() {
    private val _estado = MutableStateFlow(CodigoManualFormState())
    val estado: StateFlow<CodigoManualFormState> = _estado.asStateFlow()

    private var apertura: Any? = null

    /** Prepara el formulario cada vez que se abre la hoja; [permiteCaja] acepta también el código de una caja (Entrada). */
    fun iniciar(apertura: Any, permiteCaja: Boolean) {
        if (this.apertura === apertura) return
        this.apertura = apertura
        _estado.value = CodigoManualFormState(permiteCaja = permiteCaja)
    }

    fun onTextoChange(nuevo: String) =
        _estado.update { it.copy(texto = Validaciones.filtrarCodigo(nuevo, it.permiteCaja)) }
}
