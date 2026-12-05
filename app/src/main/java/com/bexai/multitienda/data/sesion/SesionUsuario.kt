package com.bexai.multitienda.data.sesion

import com.bexai.multitienda.model.Usuario
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/**
 * SesionUsuario: usuario que inició sesión y su token JWT (en memoria).
 * LoginViewModel lo fija al entrar; Perfil y Cuenta lo leen; cerrar sesión lo limpia.
 * RetrofitService lee [token] y lo envía en cada petición al backend.
 */
object SesionUsuario {
    private val _usuario = MutableStateFlow<Usuario?>(null)
    val usuario: StateFlow<Usuario?> = _usuario.asStateFlow()

    /** Token que devolvió el backend en el login. null = sin sesión en el backend (o modo sin conexión). */
    @Volatile
    var token: String? = null
        private set

    fun guardarToken(nuevo: String?) {
        token = nuevo
    }

    fun iniciar(usuario: Usuario) {
        _usuario.value = usuario
    }

    fun actualizar(usuario: Usuario) {
        _usuario.value = usuario
    }

    fun cerrar() {
        _usuario.value = null
        token = null
    }
}
