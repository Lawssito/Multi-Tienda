package com.bexai.multitienda.viewmodel.comun

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.bexai.multitienda.util.Validaciones
import com.bexai.multitienda.data.local.AppDatabase
import com.bexai.multitienda.data.repository.ErrorUsuario
import com.bexai.multitienda.data.repository.UsuarioRepository
import com.bexai.multitienda.data.sesion.SesionUsuario
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/** Estado de la pantalla Perfil: datos personales y cambio de contraseña. */
data class PerfilUiState(
    val email: String = "",
    val nombre: String = "",
    val telefono: String = "",
    val actual: String = "",
    val nueva: String = "",
    val confirmar: String = "",
    val errores: Map<String, String> = emptyMap(),
    val mensajeDatos: String? = null,       // confirmación o error al guardar los datos
    val mensajePassword: String? = null,    // confirmación o error al cambiar la contraseña
    val cargando: Boolean = false
)

/**
 * PerfilViewModel: el usuario logueado (SesionUsuario) edita su nombre y teléfono
 * y cambia su contraseña (pide la actual). Los cambios se guardan en Room.
 */
class PerfilViewModel(app: Application) : AndroidViewModel(app) {
    private val repository = UsuarioRepository(AppDatabase.obtener(app).usuarioDao())
    private val _uiState = MutableStateFlow(PerfilUiState())
    val uiState: StateFlow<PerfilUiState> = _uiState.asStateFlow()

    init {
        SesionUsuario.usuario.value?.let { u ->
            _uiState.update { it.copy(email = u.email, nombre = u.nombre, telefono = u.telefono.orEmpty()) }
        }
    }

    fun onNombre(v: String) = _uiState.update { it.copy(nombre = v, errores = it.errores - "nombre", mensajeDatos = null) }
    fun onTelefono(v: String) = _uiState.update { it.copy(telefono = v, errores = it.errores - "telefono", mensajeDatos = null) }
    fun onActual(v: String) = _uiState.update { it.copy(actual = v, errores = it.errores - "actual", mensajePassword = null) }
    fun onNueva(v: String) = _uiState.update { it.copy(nueva = v, errores = it.errores - "nueva", mensajePassword = null) }
    fun onConfirmar(v: String) = _uiState.update { it.copy(confirmar = v, errores = it.errores - "confirmar", mensajePassword = null) }

    fun guardarDatos() {
        val e = _uiState.value
        val id = SesionUsuario.usuario.value?.id ?: return
        val errores = buildMap {
            if (!Validaciones.nombreValido(e.nombre)) put("nombre", "El nombre debe tener al menos 3 caracteres")
            if (!Validaciones.telefonoValido(e.telefono))
                put("telefono", "Teléfono inválido (8 a 15 dígitos)")
        }
        _uiState.update { it.copy(errores = it.errores + errores) }
        if (errores.isNotEmpty()) return

        viewModelScope.launch {
            try {
                val actualizado = repository.actualizarPerfil(id, e.nombre, e.telefono)
                SesionUsuario.actualizar(actualizado)
                _uiState.update { it.copy(mensajeDatos = "Datos guardados") }
            } catch (ex: ErrorUsuario) {
                _uiState.update { it.copy(mensajeDatos = ex.message) }
            } catch (ex: Exception) {
                _uiState.update { it.copy(mensajeDatos = MENSAJE_ERROR_GENERICO) }
            }
        }
    }

    fun cambiarPassword() {
        val e = _uiState.value
        val id = SesionUsuario.usuario.value?.id ?: return
        val errores = buildMap {
            if (e.actual.isBlank()) put("actual", "Escribe tu contraseña actual")
            if (!Validaciones.passwordValida(e.nueva)) put("nueva", "La contraseña debe tener al menos 8 caracteres")
            if (e.confirmar != e.nueva) put("confirmar", "Las contraseñas no coinciden")
        }
        _uiState.update { it.copy(errores = it.errores + errores) }
        if (errores.isNotEmpty()) return

        viewModelScope.launch {
            try {
                repository.cambiarPassword(id, e.actual, e.nueva)
                _uiState.update { it.copy(actual = "", nueva = "", confirmar = "", mensajePassword = "Contraseña actualizada") }
            } catch (ex: ErrorUsuario) {
                _uiState.update { it.copy(mensajePassword = ex.message) }
            } catch (ex: Exception) {
                _uiState.update { it.copy(mensajePassword = MENSAJE_ERROR_GENERICO) }
            }
        }
    }
}
