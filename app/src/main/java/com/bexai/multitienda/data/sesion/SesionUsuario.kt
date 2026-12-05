package com.bexai.multitienda.data.sesion

import com.bexai.multitienda.model.Usuario
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/**
 * SesionUsuario: usuario que inició sesión (en memoria).
 * LoginViewModel lo fija al entrar; Perfil y Cuenta lo leen; cerrar sesión lo limpia.
 * Cuando se conecte el backend, aquí también se guardará el token JWT.
 */
object SesionUsuario {
    private val _usuario = MutableStateFlow<Usuario?>(null)
    val usuario: StateFlow<Usuario?> = _usuario.asStateFlow()

    fun iniciar(usuario: Usuario) {
        _usuario.value = usuario
    }

    fun actualizar(usuario: Usuario) {
        _usuario.value = usuario
    }

    fun cerrar() {
        _usuario.value = null
    }
}
