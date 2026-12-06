package com.bexai.multitienda.data.repository

import android.util.Log
import com.bexai.multitienda.service.OpenFoodApi
import com.bexai.multitienda.service.RetrofitService
import kotlinx.coroutines.CancellationException

/** Datos públicos de un producto, tal como los muestra la app. */
data class InfoExterna(
    val nombre: String,
    val marca: String,
    val cantidad: String,
    val nutriscore: String
)

/**
 * OpenFoodRepository: consulta la API pública Open Food Facts por código de barras.
 *
 * Es un dato extra: si no hay internet, el producto no existe allá o la API falla, devuelve
 * null y la app sigue funcionando igual con sus propios datos.
 */
class OpenFoodRepository(
    private val api: OpenFoodApi = RetrofitService.openFood   // se puede reemplazar por un mock en pruebas
) {
    suspend fun buscar(codigoBarras: String): InfoExterna? {
        if (codigoBarras.isBlank()) return null
        return try {
            val respuesta = api.producto(codigoBarras.trim())
            val cuerpo = respuesta.body()
            val producto = if (respuesta.isSuccessful && cuerpo?.status == 1) cuerpo.product else null
            val nombre = producto?.nombre?.trim().orEmpty()
            if (producto == null || nombre.isEmpty()) {
                null
            } else {
                InfoExterna(
                    nombre = nombre,
                    marca = producto.brands?.trim().orEmpty(),
                    cantidad = producto.quantity?.trim().orEmpty(),
                    nutriscore = producto.nutriscore?.trim()?.uppercase().orEmpty()
                )
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.w("OpenFood", "No se pudo consultar Open Food Facts: ${e.message}")
            null
        }
    }
}
