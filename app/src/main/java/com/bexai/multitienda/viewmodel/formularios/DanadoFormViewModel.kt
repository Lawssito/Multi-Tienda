package com.bexai.multitienda.viewmodel.formularios

import androidx.lifecycle.ViewModel
import com.bexai.multitienda.util.Validaciones
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update

/** Estado del formulario "Marcar como dañado" (HojaDanadoView). */
data class DanadoFormState(
    val cantidad: Int = 0,
    val maximo: Int = 0,
    val motivo: String = "",
    val nota: String = "",
    val intentoGuardar: Boolean = false
) {
    val faltaMotivo: Boolean get() = Validaciones.faltaMotivoDanado(intentoGuardar, cantidad, motivo)
    val valido: Boolean get() = Validaciones.danadoValido(cantidad, motivo)
}

/**
 * ViewModel del formulario de dañados: cuenta las unidades (de 0 a lo recibido), guarda motivo
 * y nota, y valida con [Validaciones]. La vista solo dibuja el estado.
 */
class DanadoFormViewModel : ViewModel() {
    private val _estado = MutableStateFlow(DanadoFormState())
    val estado: StateFlow<DanadoFormState> = _estado.asStateFlow()
    private var apertura: Any? = null

    /** Prepara el formulario cada vez que se abre la hoja ([apertura] es nueva en cada apertura). */
    fun iniciar(apertura: Any, recibido: Int, danadoActual: Int, motivo: String?, nota: String?) {
        if (this.apertura === apertura) return
        this.apertura = apertura
        _estado.value = DanadoFormState(
            cantidad = if (danadoActual > 0) danadoActual else 1.coerceAtMost(recibido),
            maximo = recibido,
            motivo = motivo.orEmpty(),
            nota = nota.orEmpty()
        )
    }

    fun restar() = _estado.update { if (it.cantidad > 0) it.copy(cantidad = it.cantidad - 1) else it }
    fun sumar() = _estado.update { if (it.cantidad < it.maximo) it.copy(cantidad = it.cantidad + 1) else it }
    fun elegirMotivo(motivo: String) = _estado.update { it.copy(motivo = motivo) }
    fun onNotaChange(nota: String) = _estado.update { it.copy(nota = Validaciones.limitar(nota, MAXIMO_NOTA)) }

    /** Marca el intento de guardar (para mostrar los errores) y dice si se puede guardar. */
    fun intentarGuardar(): Boolean {
        _estado.update { it.copy(intentoGuardar = true) }
        return _estado.value.valido
    }

    companion object {
        const val MAXIMO_NOTA = 200
    }
}
