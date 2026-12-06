package com.bexai.multitienda.viewmodel.comun

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.bexai.multitienda.data.local.AppDatabase
import com.bexai.multitienda.data.repository.ErrorUsuario
import com.bexai.multitienda.data.repository.UsuarioRepository
import com.bexai.multitienda.util.Validaciones
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/** Estado del formulario de registro. */
data class RegistroUiState(
    val nombre: String = "",
    val email: String = "",
    val telefono: String = "",
    val password: String = "",
    val confirmar: String = "",
    val errores: Map<String, String> = emptyMap(),   // campo -> mensaje
    val errorGeneral: String? = null,
    val cargando: Boolean = false,
    val registrado: Boolean = false
)

/**
 * RegistroViewModel: valida el formulario y crea la cuenta en el backend con UsuarioRepository.
 * La cuenta queda pendiente: un administrador debe aprobarla y asignarle rol antes de poder entrar.
 */
class RegistroViewModel(
    app: Application,
    private val repository: UsuarioRepository   // se recibe por constructor para poder reemplazarlo por un mock en las pruebas
) : AndroidViewModel(app) {
    // Constructor que usa la app: Android lo busca con esta firma al crear el ViewModel
    constructor(app: Application) : this(app, UsuarioRepository(AppDatabase.obtener(app).usuarioDao()))

    private val _uiState = MutableStateFlow(RegistroUiState())
    val uiState: StateFlow<RegistroUiState> = _uiState.asStateFlow()

    fun onNombre(v: String) = _uiState.update { it.copy(nombre = v, errores = it.errores - "nombre", errorGeneral = null) }
    fun onEmail(v: String) = _uiState.update { it.copy(email = v, errores = it.errores - "email", errorGeneral = null) }
    fun onTelefono(v: String) = _uiState.update { it.copy(telefono = v, errores = it.errores - "telefono", errorGeneral = null) }
    fun onPassword(v: String) = _uiState.update { it.copy(password = v, errores = it.errores - "password", errorGeneral = null) }
    fun onConfirmar(v: String) = _uiState.update { it.copy(confirmar = v, errores = it.errores - "confirmar", errorGeneral = null) }

    fun registrar() {
        val e = _uiState.value
        if (e.cargando) return
        val errores = buildMap {
            if (e.nombre.trim().length < 3) put("nombre", "El nombre debe tener al menos 3 caracteres")
            if (!Validaciones.emailValido(e.email)) put("email", "Correo inválido")
            if (e.telefono.isNotBlank() && !Regex("^\\+?[0-9 ]{8,15}$").matches(e.telefono.trim()))
                put("telefono", "Teléfono inválido (8 a 15 dígitos)")
            if (e.password.length < 8) put("password", "La contraseña debe tener al menos 8 caracteres")
            if (e.confirmar != e.password) put("confirmar", "Las contraseñas no coinciden")
        }
        _uiState.update { it.copy(errores = errores) }
        if (errores.isNotEmpty()) return

        _uiState.update { it.copy(cargando = true, errorGeneral = null) }
        viewModelScope.launch {
            try {
                repository.registrar(e.nombre, e.email, e.telefono, e.password)
                _uiState.update { it.copy(cargando = false, registrado = true) }
            } catch (ex: ErrorUsuario) {
                _uiState.update { it.copy(cargando = false, errorGeneral = ex.message) }
            } catch (ex: Exception) {
                _uiState.update { it.copy(cargando = false, errorGeneral = MENSAJE_ERROR_GENERICO) }
            }
        }
    }
}
