package com.bexai.multitienda.service

import android.util.Log
import com.bexai.multitienda.data.sesion.SesionUsuario
import okhttp3.OkHttpClient
import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory
import java.util.concurrent.TimeUnit

object RetrofitService {

    // Dirección del backend. Siempre debe terminar en "/".
    // 127.0.0.1 = el mismo emulador; el comando "adb reverse tcp:8080 tcp:8080" lo conecta al
    // puerto 8080 de tu PC (se repite cada vez que se abre el emulador).
    // Alternativa sin adb: "http://10.0.2.2:8080/" (tu PC vista desde el emulador).
    private const val URL_LOCAL = "http://127.0.0.1:8080/"
    // Backend desplegado en Render (copia aquí la URL que te muestra Render, con "/" al final)
    private const val URL_RENDER = "https://stockmulti-backend.onrender.com/"

    // Interruptor para elegir el backend: true = Render (nube), false = tu PC (local)
    private const val USAR_RENDER = false
    private val BASE_URL = if (USAR_RENDER) URL_RENDER else URL_LOCAL

    // Cliente HTTP que usa Retrofit por debajo (OkHttp).
    private val cliente: OkHttpClient by lazy {
        OkHttpClient.Builder()
            // Render gratis se duerme y tarda en despertar: se espera más que lo normal
            .connectTimeout(20, TimeUnit.SECONDS)
            .readTimeout(60, TimeUnit.SECONDS)
            // Interceptor: se ejecuta antes de CADA petición. Si hay sesión, agrega el token
            // "Authorization: Bearer <token>" para que el backend sepa quién es.
            .addInterceptor { cadena ->
                val token = SesionUsuario.token
                val peticion = if (token == null) {
                    cadena.request()
                } else {
                    cadena.request().newBuilder()
                        .header("Authorization", "Bearer $token")
                        .build()
                }
                cadena.proceed(peticion)
            }
            // Interceptor de registro: anota en Logcat (filtro "API") cada petición y cuánto tardó
            .addInterceptor { cadena ->
                val peticion = cadena.request()
                val inicio = System.currentTimeMillis()
                try {
                    val respuesta = cadena.proceed(peticion)
                    Log.d("API", "${peticion.method()} ${peticion.url().encodedPath()} -> ${respuesta.code()} (${System.currentTimeMillis() - inicio} ms)")
                    respuesta
                } catch (e: Exception) {
                    Log.w("API", "${peticion.method()} ${peticion.url().encodedPath()} FALLÓ tras ${System.currentTimeMillis() - inicio} ms: $e")
                    throw e
                }
            }
            .build()
    }

    // El objeto que se usa en toda la app: RetrofitService.api.login(...)
    val api: ApiService by lazy {
        Retrofit.Builder()
            .baseUrl(BASE_URL)                                   // 1. a dónde se conecta
            .client(cliente)                                     // 2. con timeouts y token
            .addConverterFactory(GsonConverterFactory.create())  // 3. JSON <-> data class con Gson
            .build()                                             // 4. arma Retrofit
            .create(ApiService::class.java)                      // 5. implementa tu interface
    }
}
