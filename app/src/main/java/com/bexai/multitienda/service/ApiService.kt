package com.bexai.multitienda.service

import com.bexai.multitienda.model.EstadoConteo
import com.bexai.multitienda.model.EstadoRecepcion
import com.bexai.multitienda.service.dto.DanadoRequest
import com.bexai.multitienda.service.dto.DecisionRequest
import com.bexai.multitienda.service.dto.DespachoDto
import com.bexai.multitienda.service.dto.DespachoRequest
import com.bexai.multitienda.service.dto.FijarRecibidoRequest
import com.bexai.multitienda.service.dto.IncidenciaDto
import com.bexai.multitienda.service.dto.IniciarRecepcionRequest
import com.bexai.multitienda.service.dto.LecturaRecepcionDto
import com.bexai.multitienda.service.dto.LineaRecepcionDto
import com.bexai.multitienda.service.dto.RecepcionDto
import com.bexai.multitienda.service.dto.RecibirRequest
import com.bexai.multitienda.service.dto.AccesoRequest
import com.bexai.multitienda.service.dto.AlertaRevisadaDto
import com.bexai.multitienda.service.dto.AlertaRevisadaRequest
import com.bexai.multitienda.service.dto.AprobarReposicionRequest
import com.bexai.multitienda.service.dto.MotivoRequest
import com.bexai.multitienda.service.dto.ReposicionDto
import com.bexai.multitienda.service.dto.ReposicionRequest
import com.bexai.multitienda.service.dto.ContarRequest
import com.bexai.multitienda.service.dto.ConteoDto
import com.bexai.multitienda.service.dto.DescalceDto
import com.bexai.multitienda.service.dto.IdSucursalRequest
import com.bexai.multitienda.service.dto.LineaConteoDto
import com.bexai.multitienda.service.dto.CantidadRequest
import com.bexai.multitienda.service.dto.MovimientoDto
import com.bexai.multitienda.service.dto.MovimientoRequest
import com.bexai.multitienda.service.dto.ProductoDto
import com.bexai.multitienda.service.dto.ProductoRequest
import com.bexai.multitienda.service.dto.StockDto
import com.bexai.multitienda.service.dto.SucursalDto
import com.bexai.multitienda.service.dto.SucursalRequest
import com.bexai.multitienda.service.dto.CambiarPasswordRequest
import com.bexai.multitienda.service.dto.EmailRequest
import com.bexai.multitienda.service.dto.LoginRequest
import com.bexai.multitienda.service.dto.LoginResponse
import com.bexai.multitienda.service.dto.MensajeResponse
import com.bexai.multitienda.service.dto.PerfilRequest
import com.bexai.multitienda.service.dto.RecuperacionDto
import com.bexai.multitienda.service.dto.RegistroRequest
import com.bexai.multitienda.service.dto.RestablecerRequest
import com.bexai.multitienda.service.dto.UsuarioDto
import retrofit2.Response
import retrofit2.http.Body
import retrofit2.http.DELETE
import retrofit2.http.GET
import retrofit2.http.POST
import retrofit2.http.PATCH
import retrofit2.http.PUT
import retrofit2.http.Path
import retrofit2.http.Query

/**
 * ApiService: la lista de endpoints del backend que usa la app.
 * Es una interface sin código: Retrofit genera la implementación (ver RetrofitService).
 *
 * - suspend: la petición va por internet, se espera sin congelar la pantalla.
 * - @Body: el objeto se envía como JSON. @Path: reemplaza {id} en la ruta.
 * - @Query: agrega un parámetro a la URL, por ejemplo ?sucursalId=1 (si es null no se envía).
 * - Response<T>: permite ver el código HTTP y leer el error cuando no es 2xx.
 *
 * El token NO se pasa aquí: RetrofitService lo agrega solo en cada petición.
 */
interface ApiService {

    // ---------- Autenticación (no piden token) ----------

    @POST("api/auth/login")
    suspend fun login(@Body datos: LoginRequest): Response<LoginResponse>

    @POST("api/auth/registro")
    suspend fun registrar(@Body datos: RegistroRequest): Response<UsuarioDto>

    @POST("api/auth/recuperar")
    suspend fun solicitarCodigo(@Body datos: EmailRequest): Response<MensajeResponse>

    @POST("api/auth/restablecer")
    suspend fun restablecer(@Body datos: RestablecerRequest): Response<MensajeResponse>

    // ---------- Perfil propio (con token) ----------

    @PUT("api/usuarios/me")
    suspend fun actualizarPerfil(@Body datos: PerfilRequest): Response<UsuarioDto>

    @PUT("api/usuarios/me/password")
    suspend fun cambiarPassword(@Body datos: CambiarPasswordRequest): Response<MensajeResponse>

    // ---------- Administración (con token de ADMINISTRADOR) ----------

    @GET("api/usuarios")
    suspend fun listarUsuarios(): Response<List<UsuarioDto>>

    @GET("api/usuarios/recuperaciones")
    suspend fun recuperaciones(): Response<List<RecuperacionDto>>

    @PUT("api/usuarios/{id}/acceso")
    suspend fun asignarAcceso(@Path("id") id: Long, @Body datos: AccesoRequest): Response<UsuarioDto>

    // Responde 204 sin cuerpo: Unit = "no espero nada de vuelta"
    @DELETE("api/usuarios/{id}")
    suspend fun eliminarUsuario(@Path("id") id: Long): Response<Unit>

    // ---------- Sucursales ----------

    @GET("api/sucursales")
    suspend fun listarSucursales(): Response<List<SucursalDto>>

    @POST("api/sucursales")
    suspend fun crearSucursal(@Body datos: SucursalRequest): Response<SucursalDto>

    @PATCH("api/sucursales/{id}/estado")
    suspend fun cambiarEstadoSucursal(@Path("id") id: Long, @Query("activa") activa: Boolean): Response<SucursalDto>

    // ---------- Productos ----------

    @GET("api/productos")
    suspend fun listarProductos(): Response<List<ProductoDto>>

    @PUT("api/productos/{id}")
    suspend fun actualizarProducto(@Path("id") id: Long, @Body datos: ProductoRequest): Response<ProductoDto>

    // ---------- Stock ----------

    @GET("api/stock")
    suspend fun stockPorSucursal(@Query("sucursalId") sucursalId: Long): Response<List<StockDto>>

    @GET("api/stock/producto/{id}")
    suspend fun stockPorProducto(@Path("id") productoId: Long): Response<List<StockDto>>

    // Solo GERENCIA y ADMINISTRADOR
    @GET("api/stock/global")
    suspend fun stockGlobal(): Response<List<StockDto>>

    // ---------- Movimientos ----------

    @GET("api/movimientos")
    suspend fun listarMovimientos(@Query("limite") limite: Int = 500): Response<List<MovimientoDto>>

    @POST("api/movimientos")
    suspend fun registrarMovimiento(@Body datos: MovimientoRequest): Response<MovimientoDto>

    @PUT("api/movimientos/{id}")
    suspend fun corregirMovimiento(@Path("id") id: Long, @Body datos: CantidadRequest): Response<MovimientoDto>

    @DELETE("api/movimientos/{id}")
    suspend fun eliminarMovimiento(@Path("id") id: Long): Response<Unit>

    // ---------- Conteos masivos ----------

    // Retoma el conteo EN_CURSO de la sucursal o crea uno nuevo (congela el stock)
    @POST("api/conteos")
    suspend fun iniciarConteo(@Body datos: IdSucursalRequest): Response<ConteoDto>

    @GET("api/conteos")
    suspend fun listarConteos(
        @Query("sucursalId") sucursalId: Long?,
        @Query("estado") estado: EstadoConteo = EstadoConteo.ENVIADO
    ): Response<List<ConteoDto>>

    // 404 si la sucursal todavía no tiene conteos enviados
    @GET("api/conteos/ultimo")
    suspend fun ultimoConteo(@Query("sucursalId") sucursalId: Long): Response<ConteoDto>

    // Solo GERENCIA y ADMINISTRADOR
    @GET("api/conteos/descalces")
    suspend fun descalces(): Response<List<DescalceDto>>

    @GET("api/conteos/{id}")
    suspend fun obtenerConteo(@Path("id") id: Long): Response<ConteoDto>

    @PUT("api/conteos/{id}/productos/{productoId}")
    suspend fun contar(
        @Path("id") id: Long,
        @Path("productoId") productoId: Long,
        @Body datos: ContarRequest
    ): Response<LineaConteoDto>

    @POST("api/conteos/{id}/enviar")
    suspend fun enviarConteo(@Path("id") id: Long): Response<ConteoDto>

    @POST("api/conteos/{id}/aprobar")
    suspend fun aprobarConteo(@Path("id") id: Long): Response<ConteoDto>

    @POST("api/conteos/{id}/rechazar")
    suspend fun rechazarConteo(@Path("id") id: Long): Response<ConteoDto>

    // ---------- Despachos (cajas) ----------

    @GET("api/despachos/codigo/{codigo}")
    suspend fun despachoPorCodigo(@Path("codigo") codigo: String): Response<DespachoDto>

    // Despachos que todavía no se reciben (de una sucursal, o de todas si es null)
    @GET("api/despachos")
    suspend fun despachosPendientes(@Query("sucursalId") sucursalId: Long?): Response<List<DespachoDto>>

    // Solo GERENCIA y ADMINISTRADOR
    @POST("api/despachos")
    suspend fun crearDespacho(@Body datos: DespachoRequest): Response<DespachoDto>

    // ---------- Recepciones de cajas ----------

    // Retoma la recepción en curso de esa caja en la sucursal o crea una nueva
    @POST("api/recepciones")
    suspend fun iniciarRecepcion(@Body datos: IniciarRecepcionRequest): Response<RecepcionDto>

    @GET("api/recepciones")
    suspend fun listarRecepciones(
        @Query("sucursalId") sucursalId: Long?,
        @Query("estado") estado: EstadoRecepcion = EstadoRecepcion.ENVIADA
    ): Response<List<RecepcionDto>>

    // Solo GERENCIA y ADMINISTRADOR
    @GET("api/recepciones/incidencias")
    suspend fun incidencias(): Response<List<IncidenciaDto>>

    @GET("api/recepciones/{id}")
    suspend fun obtenerRecepcion(@Path("id") id: Long): Response<RecepcionDto>

    @POST("api/recepciones/{id}/lecturas")
    suspend fun recibir(@Path("id") id: Long, @Body datos: RecibirRequest): Response<LecturaRecepcionDto>

    @PUT("api/recepciones/{id}/productos/{productoId}")
    suspend fun fijarRecibido(
        @Path("id") id: Long,
        @Path("productoId") productoId: Long,
        @Body datos: FijarRecibidoRequest
    ): Response<RecepcionDto>

    @PUT("api/recepciones/detalles/{detalleId}/danado")
    suspend fun marcarDanado(@Path("detalleId") detalleId: Long, @Body datos: DanadoRequest): Response<LineaRecepcionDto>

    @POST("api/recepciones/{id}/enviar")
    suspend fun enviarRecepcion(@Path("id") id: Long): Response<RecepcionDto>

    // Solo ENCARGADO
    @PUT("api/recepciones/detalles/{detalleId}/decision")
    suspend fun decidir(@Path("detalleId") detalleId: Long, @Body datos: DecisionRequest): Response<LineaRecepcionDto>

    @POST("api/recepciones/{id}/revisada")
    suspend fun marcarRevisada(@Path("id") id: Long): Response<RecepcionDto>

    // ---------- Reposiciones ----------

    // Sin sucursalId: todas (gerencia)
    @GET("api/reposiciones")
    suspend fun listarReposiciones(@Query("sucursalId") sucursalId: Long?): Response<List<ReposicionDto>>

    // Solo ENCARGADO (de su sucursal)
    @POST("api/reposiciones")
    suspend fun crearReposicion(@Body datos: ReposicionRequest): Response<ReposicionDto>

    // Solo GERENCIA: crea el despacho que recibirá el operador
    @POST("api/reposiciones/{id}/aprobar")
    suspend fun aprobarReposicion(@Path("id") id: Long, @Body datos: AprobarReposicionRequest): Response<ReposicionDto>

    @POST("api/reposiciones/{id}/rechazar")
    suspend fun rechazarReposicion(@Path("id") id: Long, @Body datos: MotivoRequest): Response<ReposicionDto>

    // Solo ENCARGADO: quita del historial una reposición ya resuelta
    @DELETE("api/reposiciones/{id}")
    suspend fun eliminarReposicion(@Path("id") id: Long): Response<Unit>

    // ---------- Alertas revisadas (solo GERENCIA y ADMINISTRADOR) ----------

    @GET("api/alertas/revisadas")
    suspend fun alertasRevisadas(): Response<List<AlertaRevisadaDto>>

    @POST("api/alertas/revisadas")
    suspend fun marcarAlerta(@Body datos: AlertaRevisadaRequest): Response<AlertaRevisadaDto>
}
