package com.bexai.multitienda.viewmodel.formularios

import androidx.lifecycle.ViewModel
import com.bexai.multitienda.util.Validaciones
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update

/** Estado del diálogo "Rango de fechas" del historial (fechas dd/MM/aaaa). */
data class RangoFechasFormState(
    val desde: String = "",
    val hasta: String = ""
) {
    /** Resultado de validar las dos fechas (valores en milisegundos y mensaje de error). */
    val rango: Validaciones.RangoFechas get() = Validaciones.rangoFechas(desde, hasta)
}

/** ViewModel del diálogo de rango de fechas: valida el formato y el orden con [Validaciones]. */
class RangoFechasFormViewModel : ViewModel() {
    private val _estado = MutableStateFlow(RangoFechasFormState())
    val estado: StateFlow<RangoFechasFormState> = _estado.asStateFlow()
    private var apertura: Any? = null

    /** Prepara el diálogo cada vez que se abre ([apertura] es nueva en cada apertura). */
    fun iniciar(apertura: Any, desdeInicial: String, hastaInicial: String) {
        if (this.apertura === apertura) return
        this.apertura = apertura
        _estado.value = RangoFechasFormState(desde = desdeInicial, hasta = hastaInicial)
    }

    fun onDesdeChange(texto: String) = _estado.update { it.copy(desde = texto.take(MAXIMO_FECHA)) }
    fun onHastaChange(texto: String) = _estado.update { it.copy(hasta = texto.take(MAXIMO_FECHA)) }

    companion object {
        const val MAXIMO_FECHA = 10
    }
}
