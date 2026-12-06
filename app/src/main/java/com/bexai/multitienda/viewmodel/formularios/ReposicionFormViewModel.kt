package com.bexai.multitienda.viewmodel.formularios

import androidx.lifecycle.ViewModel
import com.bexai.multitienda.util.Validaciones
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update

/** Estado del formulario "Declarar reposición" (HojaReposicionView). */
data class ReposicionFormState(
    val texto: String = "",
    val urgente: Boolean = false,
    val nota: String = ""
) {
    val cantidad: Int get() = Validaciones.aCantidad(texto)
    val valida: Boolean get() = Validaciones.cantidadValida(texto)
}

/**
 * ViewModel del formulario de reposición. Guarda los campos y decide si el formulario es válido
 * usando las reglas de [Validaciones]; la vista solo muestra el estado y avisa los toques.
 */
class ReposicionFormViewModel : ViewModel() {
    private val _estado = MutableStateFlow(ReposicionFormState())
    val estado: StateFlow<ReposicionFormState> = _estado.asStateFlow()
    private var apertura: Any? = null

    /** Prepara el formulario cada vez que se abre la hoja ([apertura] es nueva en cada apertura). */
    fun iniciar(apertura: Any, stock: Int, minimo: Int) {
        if (this.apertura === apertura) return
        this.apertura = apertura
        _estado.value = ReposicionFormState(texto = Validaciones.cantidadSugerida(stock, minimo).toString())
    }

    fun onTextoChange(nuevo: String) = _estado.update { it.copy(texto = Validaciones.soloDigitos(nuevo)) }
    fun restar() = _estado.update { it.copy(texto = (it.cantidad - 1).coerceAtLeast(0).toString()) }
    fun sumar() = _estado.update { it.copy(texto = (it.cantidad + 1).coerceAtMost(Validaciones.MAXIMO_CANTIDAD).toString()) }
    fun onUrgenteChange(urgente: Boolean) = _estado.update { it.copy(urgente = urgente) }
    fun onNotaChange(nota: String) = _estado.update { it.copy(nota = Validaciones.limitar(nota, MAXIMO_NOTA)) }

    companion object {
        const val MAXIMO_NOTA = 200
    }
}
