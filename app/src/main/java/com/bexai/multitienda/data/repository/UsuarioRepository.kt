package com.bexai.multitienda.data.repository

import com.bexai.multitienda.data.dao.UsuarioDao
import com.bexai.multitienda.data.sesion.SesionUsuario
import com.bexai.multitienda.model.Rol
import com.bexai.multitienda.model.Usuario
import com.bexai.multitienda.service.ApiService
import com.bexai.multitienda.service.RetrofitService
import com.bexai.multitienda.service.dto.AccesoRequest
import com.bexai.multitienda.service.dto.CambiarPasswordRequest
import com.bexai.multitienda.service.dto.EmailRequest
import com.bexai.multitienda.service.dto.LoginRequest
import com.bexai.multitienda.service.dto.PerfilRequest
import com.bexai.multitienda.service.dto.RegistroRequest
import com.bexai.multitienda.service.dto.RestablecerRequest
import com.bexai.multitienda.service.dto.UsuarioDto
import com.bexai.multitienda.util.Seguridad
import kotlinx.coroutines.flow.Flow

/**
 * UsuarioRepository: cuentas de usuario contra el BACKEND (Retrofit), con Room como caché.
 *
 * - Login, registro, recuperación, perfil y administración llaman a la API.
 * - Lo que devuelve el backend se guarda en Room: así la pantalla del administrador
 *   sigue leyendo sus listas como Flow, y el login funciona sin conexión con la última
 *   clave usada en este celular.
 *
 * Los ViewModel no saben de dónde salen los datos: solo llaman a estas funciones.
 * [api] se puede reemplazar por un mock en las pruebas unitarias.
 */
class UsuarioRepository(
    private val dao: UsuarioDao,
    private val api: ApiService = RetrofitService.api
) {

    companion object {
        const val CLAVE_DEMO = "opedemo123"
    }

    /** Convierte el usuario del backend al modelo de Room. [password] es el hash guardado en este celular. */
    private fun UsuarioDto.aUsuario(password: String) = Usuario(
        id = id.toInt(),
        nombre = nombre,
        email = email,
        password = password,
        rol = rol,
        sucursalId = sucursalId?.toInt(),
        telefono = telefono?.ifBlank { null },
        aprobado = aprobado,
        activo = activo
    )

    /** Hash de la clave guardado localmente para ese correo ("" si no hay: no permite login sin conexión). */
    private suspend fun claveLocal(email: String): String = dao.buscarPorEmail(email)?.password.orEmpty()

    // ---------- Datos de prueba (modo sin conexión) ----------

    /** Crea las cuentas demo la primera vez (tabla vacía), para poder entrar aunque el backend no responda. */
    suspend fun sembrarCuentasDemo() {
        if (dao.contar() > 0) return
        val clave = Seguridad.hash(CLAVE_DEMO)
        dao.insertarTodos(
            listOf(
                Usuario(nombre = "Administrador Demo", email = "admin@stockmulti.com", password = clave, rol = Rol.ADMINISTRADOR),
                Usuario(nombre = "Operador Demo", email = "operador@stockmulti.com", password = clave, rol = Rol.OPERADOR),
                Usuario(nombre = "Encargado Demo", email = "encargado@stockmulti.com", password = clave, rol = Rol.ENCARGADO, sucursalId = 1),
                Usuario(nombre = "Encargado Norte", email = "encargado.norte@stockmulti.com", password = clave, rol = Rol.ENCARGADO, sucursalId = 2),
                Usuario(nombre = "Gerencia Demo", email = "gerencia@stockmulti.com", password = clave, rol = Rol.GERENCIA)
            )
        )
    }

    // ---------- Login y registro ----------

    /**
     * Login contra el backend. Si responde bien, guarda el token en SesionUsuario y una copia
     * del usuario en Room (con el hash de la clave, para el modo sin conexión).
     * Si el backend no responde, intenta con la copia local.
     */
    suspend fun autenticar(email: String, password: String): Usuario {
        return try {
            val respuesta = llamar { api.login(LoginRequest(email.trim(), password)) }
            SesionUsuario.guardarToken(respuesta.token)
            val usuario = respuesta.usuario.aUsuario(Seguridad.hash(password))
            dao.guardar(usuario)
            usuario
        } catch (e: SinConexion) {
            SesionUsuario.guardarToken(null)
            autenticarSinConexion(email, password)
        }
    }

    /** Login con la copia local de Room (solo cuentas que ya entraron en este celular o las demo). */
    private suspend fun autenticarSinConexion(email: String, password: String): Usuario {
        val usuario = dao.buscarPorEmail(email.trim())
        if (usuario == null || usuario.password != Seguridad.hash(password)) {
            throw ErrorUsuario("Sin conexión con el servidor y no hay datos guardados de esta cuenta")
        }
        if (!usuario.aprobado) throw ErrorUsuario("Tu cuenta está pendiente de aprobación por un administrador")
        if (!usuario.activo) throw ErrorUsuario("Tu cuenta está desactivada. Contacta al administrador")
        return usuario
    }

    /** Crea la cuenta en el backend: queda pendiente hasta que el administrador la apruebe. */
    suspend fun registrar(nombre: String, email: String, telefono: String, password: String) {
        llamar { api.registrar(RegistroRequest(nombre.trim(), email.trim().lowercase(), telefono.trim(), password)) }
    }

    // ---------- Recuperación de contraseña ----------

    /** El backend genera el código; NO lo devuelve: lo ve el administrador y se lo entrega al usuario. */
    suspend fun solicitarCodigo(email: String) {
        llamar { api.solicitarCodigo(EmailRequest(email.trim())) }
    }

    /** Cambia la contraseña con el código. También actualiza la copia local, si existe. */
    suspend fun restablecer(email: String, codigo: String, nuevaPassword: String) {
        llamar { api.restablecer(RestablecerRequest(email.trim(), codigo, nuevaPassword)) }
        dao.buscarPorEmail(email.trim())?.let { dao.actualizar(it.copy(password = Seguridad.hash(nuevaPassword))) }
    }

    // ---------- Perfil (usa el token de la sesión) ----------

    suspend fun actualizarPerfil(id: Int, nombre: String, telefono: String): Usuario {
        val dto = llamar { api.actualizarPerfil(PerfilRequest(nombre.trim(), telefono.trim())) }
        val actualizado = dto.aUsuario(claveLocal(dto.email))
        dao.guardar(actualizado)
        return actualizado
    }

    suspend fun cambiarPassword(id: Int, actual: String, nueva: String) {
        llamar { api.cambiarPassword(CambiarPasswordRequest(actual, nueva)) }
        dao.buscarPorId(id)?.let { dao.actualizar(it.copy(password = Seguridad.hash(nueva))) }
    }

    // ---------- Administración (rol ADMINISTRADOR) ----------

    // Las listas salen de Room (Flow): se actualizan solas cada vez que sincronizarUsuarios() escribe.
    fun pendientes(): Flow<List<Usuario>> = dao.pendientes()

    fun aprobados(): Flow<List<Usuario>> = dao.aprobados()

    fun solicitudesRecuperacion(): Flow<List<Usuario>> = dao.conCodigoRecuperacion()

    /**
     * Trae todas las cuentas y los códigos de recuperación vigentes del backend
     * y reemplaza la copia local. Conserva el hash de clave de quienes ya entraron en este celular.
     */
    suspend fun sincronizarUsuarios() {
        val usuarios = llamar { api.listarUsuarios() }
        val codigos = llamar { api.recuperaciones() }.associateBy { it.id }
        val claves = dao.todos().associate { it.email.lowercase() to it.password }
        val ahora = System.currentTimeMillis()

        val copiaLocal = usuarios.map { dto ->
            val recuperacion = codigos[dto.id]
            dto.aUsuario(claves[dto.email.lowercase()].orEmpty()).copy(
                codigoRecuperacion = recuperacion?.codigo,
                codigoExpira = recuperacion?.let { ahora + it.segundosRestantes * 1000 }
            )
        }
        dao.borrarTodos()
        dao.insertarTodos(copiaLocal)
    }

    /** Aprueba o edita una cuenta: rol, sucursal (obligatoria para ENCARGADO) y si queda activa. */
    suspend fun asignarAcceso(id: Int, rol: Rol, sucursalId: Int?, activo: Boolean) {
        if (rol == Rol.ENCARGADO && sucursalId == null) throw ErrorUsuario("El encargado necesita una sucursal")
        val sucursal = if (rol == Rol.ENCARGADO) sucursalId?.toLong() else null
        llamar { api.asignarAcceso(id.toLong(), AccesoRequest(rol, sucursal, activo)) }
        sincronizarUsuarios()
    }

    suspend fun eliminar(id: Int) {
        llamarSinRespuesta { api.eliminarUsuario(id.toLong()) }
        sincronizarUsuarios()
    }
}
