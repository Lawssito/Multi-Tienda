package com.bexai.multitienda.service.dto

import com.google.gson.annotations.SerializedName

// =====================================================================
// DTO de la API PÚBLICA Open Food Facts (https://world.openfoodfacts.org).
// Es una API externa de terceros: no es parte de nuestro backend Spring Boot.
// =====================================================================

/** Respuesta de GET api/v2/product/{codigo}.json. status = 1 si el producto existe. */
data class OpenFoodRespuesta(
    val status: Int = 0,
    val product: OpenFoodProducto? = null
)

/** Solo los campos que pedimos con el parámetro "fields". */
data class OpenFoodProducto(
    @SerializedName("product_name") val nombre: String? = null,
    val brands: String? = null,
    val quantity: String? = null,
    @SerializedName("nutriscore_grade") val nutriscore: String? = null
)
