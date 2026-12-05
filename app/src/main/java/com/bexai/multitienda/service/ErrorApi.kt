package com.bexai.multitienda.service

import com.bexai.multitienda.service.dto.ErrorResponse
import com.google.gson.Gson
import retrofit2.Response

/**
 * Cuando el backend responde con error (400, 401, 403, 404, 409...), el cuerpo trae un ErrorResponse:
 * { "status": 400, "mensaje": "Datos inválidos", "errores": { "nombre": "El nombre es obligatorio" } }
 * Esta función lo lee y devuelve el texto para mostrar en la pantalla.
 */
fun Response<*>.mensajeError(): String {
    val texto = errorBody()?.string()
    val error = runCatching { Gson().fromJson(texto, ErrorResponse::class.java) }.getOrNull()
    // Si hay errores por campo, se muestra el primero (es más claro que "Datos inválidos")
    return error?.errores?.values?.firstOrNull()
        ?: error?.mensaje
        ?: "Error del servidor (${code()})"
}
