package com.bexai.multitienda.viewmodel.formularios

import androidx.lifecycle.ViewModel
import com.bexai.multitienda.util.Validaciones
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update

/** Estado del diálogo "Crear despacho" de Gerencia (cantidad y proveedor). */
data class DespachoFormState(
    val cantidadTexto: String = "",
    val proveedor: String = ""
) {
    val cantidad: Int get() = Validaciones.aCantidad(cantidadTexto)
    val valida: Boolean get() = Validaciones.cantidadValida(cantidadTexto)
}

/** ViewModel del diálogo de despacho: valida la cantidad con [Validaciones]. */
class DespachoFormViewModel : ViewModel() {
    private val _estado = MutableStateFlow(DespachoFormState())
    val estado: StateFlow<DespachoFormState> = _estado.asStateFlow()
    private var apertura: Any? = null

    /** Prepara el diálogo cada vez que se abre ([apertura] es nueva en cada apertura). */
    fun iniciar(apertura: Any, cantidadAlerta: Int) {
        if (this.apertura === apertura) return
        this.apertura = apertura
        _estado.value = DespachoFormState(cantidadTexto = Validaciones.cantidadInicial(cantidadAlerta).toString())
    }

    fun onCantidadChange(texto: String) = _estado.update { it.copy(cantidadTexto = Validaciones.soloDigitos(texto)) }
    fun onProveedorChange(texto: String) = _estado.update { it.copy(proveedor = Validaciones.limitar(texto, MAXIMO_PROVEEDOR)) }

    companion object {
        const val MAXIMO_PROVEEDOR = 60
    }
}
