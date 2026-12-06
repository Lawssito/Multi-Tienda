package com.bexai.multitienda.data.repository

import android.util.Log
import com.bexai.multitienda.service.mensajeError
import kotlinx.coroutines.CancellationException
import retrofit2.Response
import java.io.IOException

/** Error de una regla de negocio o del backend: su mensaje se muestra tal cual en la pantalla. */
open class ErrorUsuario(mensaje: String) : Exception(mensaje)

/** No hubo respuesta del backend (sin internet, backend apagado o URL incorrecta). */
class SinConexion : ErrorUsuario("No se pudo conectar con el servidor. Revisa tu conexión e intenta de nuevo")

/*
 * Funciones comunes de los repositorios para llamar al backend con Retrofit.
 * - Sin respuesta del servidor (IOException) -> SinConexion.
 * - Respuesta de error (4xx/5xx) -> ErrorUsuario con el mensaje que mandó el backend.
 */

/** Ejecuta la petición y devuelve el cuerpo de la respuesta (el JSON ya convertido a data class). */
internal suspend fun <T> llamar(peticion: suspend () -> Response<T>): T {
    val respuesta = enviar(peticion)
    return respuesta.body() ?: throw ErrorUsuario("El servidor respondió sin datos")
}

/** Igual que [llamar], para respuestas sin cuerpo (por ejemplo DELETE -> 204). */
internal suspend fun <T> llamarSinRespuesta(peticion: suspend () -> Response<T>) {
    enviar(peticion)
}

private suspend fun <T> enviar(peticion: suspend () -> Response<T>): Response<T> {
    val respuesta = try {
        peticion()
    } catch (e: IOException) {
        throw SinConexion()
    }
    if (!respuesta.isSuccessful) throw ErrorUsuario(respuesta.mensajeError())
    return respuesta
}

/** Para refrescos en segundo plano: si falla (por ejemplo sin conexión) se sigue con lo guardado en Room. */
internal suspend fun intentar(accion: suspend () -> Unit) {
    try {
        accion()
    } catch (e: CancellationException) {
        throw e   // la pantalla se cerró: se deja cancelar normalmente
    } catch (e: Exception) {
        // sin conexión, sin permiso o respuesta inesperada: la pantalla sigue con la copia local
        Log.w("Sincronizacion", "No se pudo actualizar desde el backend: ${e.message}")
    }
}
