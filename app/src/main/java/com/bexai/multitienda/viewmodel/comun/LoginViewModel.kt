package com.bexai.multitienda.viewmodel.comun

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.bexai.multitienda.util.Validaciones
import com.bexai.multitienda.data.local.AppDatabase
import com.bexai.multitienda.data.local.DemoDataSeeder
import com.bexai.multitienda.data.repository.ErrorUsuario
import com.bexai.multitienda.data.repository.InventarioRepository
import com.bexai.multitienda.data.repository.intentar
import com.bexai.multitienda.data.repository.UsuarioRepository
import com.bexai.multitienda.data.sesion.SesionSucursal
import com.bexai.multitienda.data.sesion.SesionUsuario
import com.bexai.multitienda.model.LoginModel
import com.bexai.multitienda.model.Usuario
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/**
 * LoginViewModel: valida el formulario (formato de correo y contraseña de 8+ caracteres) y
 * autentica con UsuarioRepository (backend con Retrofit; sin conexión usa la copia de Room).
 * La pantalla solo muestra [uiState].
 *
 * Al autenticar guarda el usuario en SesionUsuario y, si tiene sucursal asignada (encargado),
 * la fija en SesionSucursal antes de entrar, para que su grafo parta en ella.
 */
class LoginViewModel(app: Application) : AndroidViewModel(app) {
    private val _uiState = MutableStateFlow(LoginModel())
    val uiState: StateFlow<LoginModel> = _uiState.asStateFlow()
    private val db = AppDatabase.obtener(app)
    private val repository = UsuarioRepository(db.usuarioDao())

    fun onEmailChange(emailNuevo: String) {
        _uiState.update { it.copy(email = emailNuevo, emailError = null, errorGeneral = null) }
    }

    fun onPasswordChange(passwordNuevo: String) {
        _uiState.update { it.copy(password = passwordNuevo, passwordError = null, errorGeneral = null) }
    }

    fun onLoginClick() {
        val estado = _uiState.value
        if (estado.cargando) return   // evita un doble toque en "Iniciar sesión"

        val emailInvalido = when {
            estado.email.isBlank() -> "Ingrese correo"
            !Validaciones.emailValido(estado.email) -> "Correo invalido"
            else -> null
        }
        val passInvalido = when {
            estado.password.isBlank() -> "Ingrese contraseña"
            !Validaciones.passwordValida(estado.password) -> "Contraseña debe tener al menos 8 caracteres"
            else -> null
        }
        _uiState.update { it.copy(emailError = emailInvalido, passwordError = passInvalido) }
        if (emailInvalido != null || passInvalido != null) return

        _uiState.update { it.copy(cargando = true, errorGeneral = null) }
        viewModelScope.launch {
            try {
                // Cuentas demo locales: permiten entrar aunque el backend no responda
                repository.sembrarCuentasDemo()

                val usuario = repository.autenticar(estado.email, estado.password)
                if (SesionUsuario.token != null) {
                    // Con sesión en el backend: se trae el inventario a Room antes de entrar.
                    // Si algo falla, cada pantalla vuelve a intentarlo al abrirse.
                    intentar { InventarioRepository(db).sincronizar() }
                } else {
                    // Modo sin conexión: datos de prueba locales (solo se crean si no existen)
                    DemoDataSeeder.sembrar(db)
                }
                entrar(usuario)
            } catch (e: ErrorUsuario) {
                _uiState.update { it.copy(cargando = false, errorGeneral = e.message) }
            } catch (e: Exception) {
                _uiState.update { it.copy(cargando = false, errorGeneral = MENSAJE_ERROR_GENERICO) }
            }
        }
    }

    /** Guarda la sesión, fija la sucursal asignada (si tiene) y recién entonces navega. */
    private suspend fun entrar(usuario: Usuario) {
        SesionUsuario.iniciar(usuario)
        usuario.sucursalId?.let { id ->
            val nombre = db.sucursalDao().buscarPorId(id)?.nombre.orEmpty()
            SesionSucursal.fijar(id, nombre)
        }
        _uiState.update { it.copy(cargando = false, errorGeneral = null, rolAutenticado = usuario.rol) }
    }
}
