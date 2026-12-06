package com.bexai.multitienda.viewmodel.formularios

import androidx.lifecycle.ViewModel
import com.bexai.multitienda.util.Validaciones
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update

/** Estado del diálogo con un texto (motivo u observación) de Gerencia. */
data class TextoFormState(
    val texto: String = "",
    val obligatorio: Boolean = false
) {
    val valido: Boolean get() = Validaciones.textoValido(texto, obligatorio)
}

/** ViewModel del diálogo de texto: limita el largo y valida con [Validaciones]. */
class TextoFormViewModel : ViewModel() {
    private val _estado = MutableStateFlow(TextoFormState())
    val estado: StateFlow<TextoFormState> = _estado.asStateFlow()
    private var apertura: Any? = null

    /** Prepara el diálogo cada vez que se abre ([apertura] es nueva en cada apertura). */
    fun iniciar(apertura: Any, obligatorio: Boolean) {
        if (this.apertura === apertura) return
        this.apertura = apertura
        _estado.value = TextoFormState(obligatorio = obligatorio)
    }

    fun onTextoChange(nuevo: String) = _estado.update { it.copy(texto = Validaciones.limitar(nuevo, MAXIMO)) }

    companion object {
        const val MAXIMO = 200
    }
}
