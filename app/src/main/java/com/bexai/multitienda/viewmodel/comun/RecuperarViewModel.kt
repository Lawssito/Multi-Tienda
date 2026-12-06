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

/** Estado de la recuperación de contraseña (dos pasos: pedir código y restablecer). */
data class RecuperarUiState(
    val email: String = "",
    val codigo: String = "",
    val nueva: String = "",
    val confirmar: String = "",
    val codigoEnviado: Boolean = false,
    val errores: Map<String, String> = emptyMap(),
    val errorGeneral: String? = null,
    val cargando: Boolean = false,
    val restablecida: Boolean = false
)

/**
 * RecuperarViewModel (usa UsuarioRepository contra el backend):
 * 1. Genera un código de 6 dígitos que vence en 15 minutos.
 * 2. Cambia la contraseña con ese código (es de un solo uso).
 *
 * Nota: el proyecto no tiene servicio de correo. El código no se muestra aquí:
 * lo ve el administrador en su pantalla y se lo entrega al usuario.
 */
class RecuperarViewModel(
    app: Application,
    private val repository: UsuarioRepository   // se recibe por constructor para poder reemplazarlo por un mock en las pruebas
) : AndroidViewModel(app) {
    // Constructor que usa la app: Android lo busca con esta firma al crear el ViewModel
    constructor(app: Application) : this(app, UsuarioRepository(AppDatabase.obtener(app).usuarioDao()))

    private val _uiState = MutableStateFlow(RecuperarUiState())
    val uiState: StateFlow<RecuperarUiState> = _uiState.asStateFlow()

    fun onEmail(v: String) = _uiState.update { it.copy(email = v, errores = it.errores - "email", errorGeneral = null) }
    fun onCodigo(v: String) = _uiState.update { it.copy(codigo = v.filter(Char::isDigit).take(6), errores = it.errores - "codigo", errorGeneral = null) }
    fun onNueva(v: String) = _uiState.update { it.copy(nueva = v, errores = it.errores - "nueva", errorGeneral = null) }
    fun onConfirmar(v: String) = _uiState.update { it.copy(confirmar = v, errores = it.errores - "confirmar", errorGeneral = null) }

    fun pedirCodigo() {
        val e = _uiState.value
        if (e.cargando) return
        if (!Validaciones.emailValido(e.email)) {
            _uiState.update { it.copy(errores = mapOf("email" to "Correo inválido")) }
            return
        }
        _uiState.update { it.copy(cargando = true, errorGeneral = null) }
        viewModelScope.launch {
            try {
                repository.solicitarCodigo(e.email)
                _uiState.update { it.copy(cargando = false, codigoEnviado = true) }
            } catch (ex: ErrorUsuario) {
                _uiState.update { it.copy(cargando = false, errorGeneral = ex.message) }
            } catch (ex: Exception) {
                _uiState.update { it.copy(cargando = false, errorGeneral = MENSAJE_ERROR_GENERICO) }
            }
        }
    }

    fun restablecer() {
        val e = _uiState.value
        if (e.cargando) return
        val errores = buildMap {
            if (e.codigo.length != 6) put("codigo", "El código tiene 6 dígitos")
            if (!Validaciones.passwordValida(e.nueva)) put("nueva", "La contraseña debe tener al menos 8 caracteres")
            if (e.confirmar != e.nueva) put("confirmar", "Las contraseñas no coinciden")
        }
        _uiState.update { it.copy(errores = errores) }
        if (errores.isNotEmpty()) return

        _uiState.update { it.copy(cargando = true, errorGeneral = null) }
        viewModelScope.launch {
            try {
                repository.restablecer(e.email, e.codigo, e.nueva)
                _uiState.update { it.copy(cargando = false, restablecida = true) }
            } catch (ex: ErrorUsuario) {
                _uiState.update { it.copy(cargando = false, errorGeneral = ex.message) }
            } catch (ex: Exception) {
                _uiState.update { it.copy(cargando = false, errorGeneral = MENSAJE_ERROR_GENERICO) }
            }
        }
    }
}
