package com.bexai.multitienda.model

/**
 * Estado del formulario de login: lo que se escribe, los errores de cada campo,
 * si se está esperando al servidor y el rol con el que se entra al autenticar.
 */
data class LoginModel(
    val email: String = "",
    val password: String = "",
    val passwordError: String? = null,
    val emailError: String? = null,
    val errorGeneral: String? = null,
    val cargando: Boolean = false,
    val rolAutenticado: Rol? = null
)
