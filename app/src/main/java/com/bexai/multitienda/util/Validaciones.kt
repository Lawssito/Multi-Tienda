package com.bexai.multitienda.util

/**
 * Validaciones: reglas de formato que usan varios formularios.
 * Se escriben con Regex (y no con android.util.Patterns) para poder probarlas en la JVM,
 * sin emulador.
 */
object Validaciones {
    private val EMAIL = Regex("^[A-Za-z0-9._%+-]+@[A-Za-z0-9.-]+\\.[A-Za-z]{2,}$")

    /** true si [correo] (sin espacios a los lados) tiene formato de correo: usuario@dominio.ext */
    fun emailValido(correo: String): Boolean = EMAIL.matches(correo.trim())
}
