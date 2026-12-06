package com.bexai.multitienda.viewmodel.formularios

import androidx.lifecycle.ViewModel
import com.bexai.multitienda.model.Rol
import com.bexai.multitienda.model.Usuario
import com.bexai.multitienda.util.Validaciones
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update

/** Estado del diálogo "Aprobar cuenta / Editar acceso" del administrador. */
data class AccesoFormState(
    val rol: Rol = Rol.OPERADOR,
    val sucursalId: Int? = null,
    val activo: Boolean = true
) {
    /** Un encargado necesita una sucursal asignada. */
    val faltaSucursal: Boolean get() = Validaciones.faltaSucursal(rol, sucursalId)
}

/** ViewModel del diálogo de acceso: guarda rol, sucursal y estado, y valida con [Validaciones]. */
class AccesoFormViewModel : ViewModel() {
    private val _estado = MutableStateFlow(AccesoFormState())
    val estado: StateFlow<AccesoFormState> = _estado.asStateFlow()
    private var apertura: Any? = null

    /** Prepara el diálogo cada vez que se abre ([apertura] es nueva en cada apertura). */
    fun iniciar(apertura: Any, usuario: Usuario) {
        if (this.apertura === apertura) return
        this.apertura = apertura
        _estado.value = AccesoFormState(
            rol = usuario.rol,
            sucursalId = usuario.sucursalId,
            // Pendiente: se aprueba activa por defecto. Ya aprobada: parte con su estado actual.
            activo = if (usuario.aprobado) usuario.activo else true
        )
    }

    fun elegirRol(rol: Rol) = _estado.update { it.copy(rol = rol) }
    fun elegirSucursal(id: Int) = _estado.update { it.copy(sucursalId = id) }
    fun onActivoChange(activo: Boolean) = _estado.update { it.copy(activo = activo) }
}
