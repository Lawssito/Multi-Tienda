package com.bexai.multitienda.util

import java.security.MessageDigest

/**
 * Seguridad: convierte una contraseña en su hash SHA-256 (64 caracteres hexadecimales).
 * En Room se guarda solo el hash; para validar el login se compara el hash de lo escrito
 * con el guardado. Así, aunque alguien abra la base, no ve las contraseñas.
 */
object Seguridad {
    fun hash(texto: String): String =
        MessageDigest.getInstance("SHA-256")
            .digest(texto.toByteArray(Charsets.UTF_8))
            .joinToString("") { "%02x".format(it) }
}
