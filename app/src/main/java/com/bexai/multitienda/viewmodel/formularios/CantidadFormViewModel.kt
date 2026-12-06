package com.bexai.multitienda.viewmodel.formularios

import androidx.lifecycle.ViewModel
import com.bexai.multitienda.model.TipoMovimiento
import com.bexai.multitienda.util.Validaciones
import com.bexai.multitienda.viewmodel.operador.HojaCantidad
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update

/** Estado del formulario de cantidad (HojaCantidadView): entrada, salida, ajuste, conteo y recepción. */
data class CantidadFormState(
    val hoja: HojaCantidad? = null,
    val texto: String = "",
    val opcion: String? = null,
    val motivoOtro: String = ""
) {
    val cantidad: Int get() = Validaciones.aCantidad(texto)
    private val esSalida: Boolean get() = hoja != null && !hoja.esAjuste && hoja.tipo == TipoMovimiento.SALIDA
    val minimo: Int get() = if (hoja != null && (hoja.esAjuste || hoja.esConteo || hoja.esRecepcion)) 0 else 1
    val maximo: Int get() = if (esSalida) hoja!!.stockBase else Validaciones.MAXIMO_CANTIDAD
    val cantidadValida: Boolean get() = Validaciones.cantidadEnRango(texto, minimo, maximo)
    val motivo: String get() = if (opcion == CantidadFormViewModel.OTRO) motivoOtro.trim() else opcion.orEmpty()
    val motivoValido: Boolean get() = Validaciones.motivoValido(hoja?.esAjuste == true, motivo)
}

/**
 * ViewModel del formulario de cantidad. Guarda el texto, el motivo elegido y calcula los límites
 * y la validez con [Validaciones]; la vista solo dibuja el estado y avisa los toques.
 */
class CantidadFormViewModel : ViewModel() {
    private val _estado = MutableStateFlow(CantidadFormState())
    val estado: StateFlow<CantidadFormState> = _estado.asStateFlow()

    private var apertura: Any? = null

    /** Prepara el formulario cada vez que se abre la hoja ([apertura] es nueva en cada apertura). */
    fun iniciar(apertura: Any, hoja: HojaCantidad) {
        if (this.apertura === apertura) return
        this.apertura = apertura
        _estado.value = CantidadFormState(
            hoja = hoja,
            texto = hoja.cantidadInicial.toString(),
            // Si el motivo guardado es uno de los botones, se marca; si no, era "Otro" con texto
            opcion = when {
                hoja.motivoInicial.isBlank() -> null
                hoja.motivoInicial in MOTIVOS_AJUSTE -> hoja.motivoInicial
                else -> OTRO
            },
            motivoOtro = if (hoja.motivoInicial in MOTIVOS_AJUSTE) "" else hoja.motivoInicial
        )
    }

    fun onTextoChange(nuevo: String) = _estado.update { it.copy(texto = Validaciones.soloDigitos(nuevo)) }
    fun restar() = _estado.update { it.copy(texto = (it.cantidad - 1).coerceIn(it.minimo, it.maximo).toString()) }
    fun sumar() = _estado.update { it.copy(texto = (it.cantidad + 1).coerceIn(it.minimo, it.maximo).toString()) }
    fun usarAtajo(atajo: Int) = _estado.update { it.copy(texto = atajo.coerceAtMost(it.maximo).toString()) }
    fun elegirOpcion(op: String) = _estado.update { it.copy(opcion = op) }
    fun onMotivoOtroChange(texto: String) = _estado.update { it.copy(motivoOtro = Validaciones.limitar(texto, MAXIMO_MOTIVO)) }

    companion object {
        const val MAXIMO_MOTIVO = 120
        const val OTRO = "Otro"
        /** Motivos de ajuste de un toque. "Otro" pide escribir el motivo. */
        val MOTIVOS_AJUSTE = listOf("Merma", "Dañado", "Contado mal", OTRO)
    }
}
