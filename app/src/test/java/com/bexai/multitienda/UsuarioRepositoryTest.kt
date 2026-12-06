package com.bexai.multitienda

import com.bexai.multitienda.data.dao.UsuarioDao
import com.bexai.multitienda.data.repository.ErrorUsuario
import com.bexai.multitienda.data.repository.UsuarioRepository
import com.bexai.multitienda.data.sesion.SesionUsuario
import com.bexai.multitienda.model.Rol
import com.bexai.multitienda.model.Usuario
import com.bexai.multitienda.service.ApiService
import com.bexai.multitienda.service.dto.LoginRequest
import com.bexai.multitienda.service.dto.LoginResponse
import com.bexai.multitienda.service.dto.UsuarioDto
import com.bexai.multitienda.util.Seguridad
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.mockk
import kotlinx.coroutines.test.runTest
import okhttp3.MediaType
import okhttp3.ResponseBody
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.fail
import org.junit.Before
import org.junit.Test
import retrofit2.Response
import java.io.IOException

/**
 * Componente 1: UsuarioRepository (login y registro contra el backend, con Room como copia local).
 *
 * Se MOCKEAN las dos dependencias de red y base de datos:
 *  - ApiService (Retrofit): para decidir qué "responde" el backend sin conectarse.
 *  - UsuarioDao (Room): para no necesitar una base de datos real.
 * Lo que se prueba es la lógica del repositorio: guardar token, usar la copia local sin conexión
 * y traducir los errores del backend.
 */
class UsuarioRepositoryTest {

    private val dao: UsuarioDao = mockk(relaxed = true)
    private val api: ApiService = mockk()
    private lateinit var repositorio: UsuarioRepository

    @Before
    fun setUp() {
        SesionUsuario.cerrar()   // la sesión es global: se limpia antes de cada prueba
        repositorio = UsuarioRepository(dao, api)
    }

    private fun usuarioDto() = UsuarioDto(
        id = 1, nombre = "Operador Demo", email = "operador@stockmulti.com", telefono = null,
        rol = Rol.OPERADOR, aprobado = true, activo = true, sucursalId = null, sucursalNombre = null
    )

    private fun usuarioLocal(aprobado: Boolean = true) = Usuario(
        id = 1, nombre = "Operador Demo", email = "operador@stockmulti.com",
        password = Seguridad.hash("opedemo123"), rol = Rol.OPERADOR, aprobado = aprobado
    )

    /** Ejecuta [bloque] y devuelve el ErrorUsuario que lanza (la prueba falla si no lanza ninguno). */
    private suspend fun errorAl(bloque: suspend () -> Unit): ErrorUsuario {
        try {
            bloque()
        } catch (e: ErrorUsuario) {
            return e
        }
        fail("Debía lanzar ErrorUsuario")
        throw IllegalStateException()
    }

    @Test
    fun `login correcto guarda el token y la copia del usuario en Room`() = runTest {
        // Arrange: el backend acepta las credenciales
        coEvery { api.login(LoginRequest("operador@stockmulti.com", "opedemo123")) } returns
            Response.success(LoginResponse("token-123", usuarioDto()))

        // Act: el correo llega con espacios, el repositorio los recorta
        val usuario = repositorio.autenticar("  operador@stockmulti.com ", "opedemo123")

        // Assert
        assertEquals("token-123", SesionUsuario.token)
        assertEquals(Rol.OPERADOR, usuario.rol)
        assertEquals(Seguridad.hash("opedemo123"), usuario.password) // en Room solo va el hash
        coVerify(exactly = 1) { dao.guardar(any()) }
    }

    @Test
    fun `sin conexion entra con la copia local si la clave coincide`() = runTest {
        coEvery { api.login(any()) } throws IOException("sin red")
        coEvery { dao.buscarPorEmail("operador@stockmulti.com") } returns usuarioLocal()

        val usuario = repositorio.autenticar("operador@stockmulti.com", "opedemo123")

        assertEquals("Operador Demo", usuario.nombre)
        assertNull(SesionUsuario.token) // sin backend no hay token
    }

    @Test
    fun `un error del backend se muestra con el mensaje que mando el servidor`() = runTest {
        val json = """{"status":401,"mensaje":"Correo o contraseña incorrectos","errores":null}"""
        coEvery { api.login(any()) } returns Response.error(
            401, ResponseBody.create(MediaType.parse("application/json"), json)
        )

        val error = errorAl { repositorio.autenticar("operador@stockmulti.com", "clave-mala") }

        assertEquals("Correo o contraseña incorrectos", error.message)
    }

}
