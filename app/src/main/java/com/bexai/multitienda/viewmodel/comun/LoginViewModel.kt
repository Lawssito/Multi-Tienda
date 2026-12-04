package com.bexai.multitienda.viewmodel.comun

import android.app.Application
import android.util.Patterns
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.bexai.multitienda.data.local.AppDatabase
import com.bexai.multitienda.data.local.DemoDataSeeder
import com.bexai.multitienda.data.repository.UsuarioRepository
import com.bexai.multitienda.data.sesion.SesionSucursal
import com.bexai.multitienda.model.LoginModel
import com.bexai.multitienda.model.Usuario
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/**
 * LoginViewModel: valida el formulario (formato de correo y contraseña de 8+ caracteres) y
 * autentica con UsuarioRepository. La pantalla solo muestra [uiState].
 *
 * Si el usuario es un encargado con sucursal asignada, antes de dejarlo entrar fija esa
 * sucursal (id y nombre leído de Room) en SesionSucursal, para que su grafo parta en ella.
 */
class LoginViewModel(app: Application) : AndroidViewModel(app) {
    private val _uiState = MutableStateFlow(LoginModel())
    val uiState : StateFlow<LoginModel> = _uiState.asStateFlow()
    private val repository = UsuarioRepository()
    private val db = AppDatabase.obtener(app)
    private val errores = manejadorErrores("LoginViewModel")

    // Entrada en curso del encargado (evita lanzarla dos veces con un doble toque en Ingresar)
    private var entrada: Job? = null

    fun onEmailChange(emailNuevo : String) {
        _uiState.update { it.copy(email = emailNuevo, emailError =  null, errorGeneral  = null) }
    }

    fun onPasswordChange(passwordNuevo : String) {
        _uiState.update { it.copy(password = passwordNuevo, passwordError =  null, errorGeneral  = null) }
    }

    fun onLoginClick() {
        val estado = _uiState.value

        val emailInvalido = when {
            estado.email.isBlank() -> "Ingrese correo"
            !Patterns.EMAIL_ADDRESS.matcher(estado.email).matches() -> "Correo invalido"
            else -> null
        }

        val passInvalido = when {
            estado.password.isBlank() -> "Ingrese contraseña"
            estado.password.length < 8 -> "Contraseña debe tener al menos 8 caracteres"
            else -> null
        }

        _uiState.update { it.copy(emailError = emailInvalido, passwordError = passInvalido) }

        if (emailInvalido == null && passInvalido == null) {
            val usuario = repository.autenticar(estado.email, estado.password)

            if (usuario == null) {
                _uiState.update { it.copy(errorGeneral = "Correo o contraseña incorrectos") }
            } else if (usuario.sucursalId != null) {
                fijarSucursalYEntrar(usuario, usuario.sucursalId)
            } else {
                _uiState.update { it.copy(errorGeneral = null, usuarioAutenticado = usuario) }
            }
        }
    }

    /**
     * Fija la sucursal asignada del usuario en SesionSucursal y recién entonces lo marca como
     * autenticado (así la navegación ocurre con la sucursal ya lista). El id se fija de
     * inmediato; el nombre se busca en Room (sembrando antes los datos de prueba si la base
     * está vacía, por ejemplo en la primera ejecución).
     */
    private fun fijarSucursalYEntrar(usuario: Usuario, sucursalId: Int) {
        if (entrada?.isActive == true) return
        SesionSucursal.fijar(sucursalId, "")
        entrada = viewModelScope.launch(errores) {
            try {
                DemoDataSeeder.sembrar(db)
                val nombre = db.sucursalDao().buscarPorId(sucursalId)?.nombre ?: ""
                SesionSucursal.fijar(sucursalId, nombre)
            } finally {
                // Aunque falle la lectura del nombre, el encargado entra con su sucursal por id
                _uiState.update { it.copy(errorGeneral = null, usuarioAutenticado = usuario) }
            }
        }
    }

}