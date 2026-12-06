package com.bexai.multitienda.service

import com.bexai.multitienda.service.dto.OpenFoodRespuesta
import retrofit2.Response
import retrofit2.http.GET
import retrofit2.http.Path
import retrofit2.http.Query

/**
 * OpenFoodApi: endpoint de la API pública Open Food Facts (base de datos abierta de alimentos).
 *
 * Es distinta de [ApiService]: otro servidor, otra URL base y SIN token (nunca se envía nuestro
 * JWT a un tercero). Se crea en RetrofitService.openFood.
 */
interface OpenFoodApi {

    /** Busca un producto por su código de barras y pide solo los campos que usa la app. */
    @GET("api/v2/product/{codigo}.json")
    suspend fun producto(
        @Path("codigo") codigo: String,
        @Query("fields") campos: String = "product_name,brands,quantity,nutriscore_grade"
    ): Response<OpenFoodRespuesta>
}
