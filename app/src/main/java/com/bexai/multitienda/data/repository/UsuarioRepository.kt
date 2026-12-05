package com.bexai.multitienda.data.repository

import com.bexai.multitienda.data.dao.UsuarioDao
import com.bexai.multitienda.model.Rol
import com.bexai.multitienda.model.Usuario
import com.bexai.multitienda.util.Seguridad
import kotlinx.coroutines.flow.Flow
import kotlin.random.Random

/** Error de una regla de negocio: su mensaje se muestra tal cual en la pantalla. */
class ErrorUsuario(mensaje: String) : Exception(mensaje)

/**
 * UsuarioRepository: toda la lógica de cuentas sobre Room.
 * Login, registro, recuperación de contraseña, perfil y administración de usuarios.
 *
 * Los ViewModel solo llaman a estas funciones; cuando se conecte el backend con Retrofit,
 * se cambia el interior de este repositorio y las pantallas no se tocan.
 * Si una regla no se cumple se lanza [ErrorUsuario] con el mensaje para el usuario.
 */
class UsuarioRepository(private val dao: UsuarioDao) {

    companion object {
        const val CLAVE_DEMO = "opedemo123"
        private const val MINUTOS_CODIGO = 15
    }

    // ---------- Datos de prueba ----------

    /** Crea las cuentas demo la primera vez (la tabla está vacía). Mismas cuentas que el backend. */
    suspend fun sembrarCuentasDemo() {
        if (dao.contar() > 0) return
        val clave = Seguridad.hash(CLAVE_DEMO)
        dao.insertarTodos(
            listOf(
                Usuario(nombre = "Administrador Demo", email = "admin@stockmulti.com", password = clave, rol = Rol.ADMINISTRADOR),
                Usuario(nombre = "Operador Demo", email = "operador@stockmulti.com", password = clave, rol = Rol.OPERADOR),
                // Encargado de la Sucursal Centro (id 1 en DemoDataSeeder)
                Usuario(nombre = "Encargado Demo", email = "encargado@stockmulti.com", password = clave, rol = Rol.ENCARGADO, sucursalId = 1),
                // Encargado de la Sucursal Norte (id 2 en DemoDataSeeder)
                Usuario(nombre = "Encargado Norte", email = "encargado.norte@stockmulti.com", password = clave, rol = Rol.ENCARGADO, sucursalId = 2),
                Usuario(nombre = "Gerencia Demo", email = "gerencia@stockmulti.com", password = clave, rol = Rol.GERENCIA)
            )
        )
    }

    // ---------- Login y registro ----------

    /** Devuelve el usuario si correo y clave son correctos y la cuenta está aprobada. */
    suspend fun autenticar(email: String, password: String): Usuario {
        val usuario = dao.buscarPorEmail(email.trim())
        // Mismo mensaje si el correo no existe o la clave está mal: no revela qué correos existen
        if (usuario == null || usuario.password != Seguridad.hash(password)) {
            throw ErrorUsuario("Correo o contraseña incorrectos")
        }
        if (!usuario.aprobado) {
            throw ErrorUsuario("Tu cuenta está pendiente de aprobación por un administrador")
        }
        if (!usuario.activo) {
            throw ErrorUsuario("Tu cuenta está desactivada. Contacta al administrador")
        }
        return usuario
    }

    /** Crea una cuenta pendiente (aprobado = false) con rol OPERADOR por defecto. */
    suspend fun registrar(nombre: String, email: String, telefono: String, password: String) {
        val correo = email.trim().lowercase()
        if (dao.buscarPorEmail(correo) != null) throw ErrorUsuario("Ya existe una cuenta con ese correo")
        dao.insertar(
            Usuario(
                nombre = nombre.trim(),
                email = correo,
                telefono = telefono.trim().ifBlank { null },
                password = Seguridad.hash(password),
                rol = Rol.OPERADOR,
                aprobado = false,
                activo = false
            )
        )
    }

    // ---------- Recuperación de contraseña ----------

    /**
     * Genera un código de 6 dígitos que vence en 15 minutos.
     * El código NO se devuelve a la pantalla: solo lo ve el administrador,
     * que se lo entrega al usuario (no hay servicio de correo).
     */
    suspend fun solicitarCodigo(email: String) {
        val usuario = dao.buscarPorEmail(email.trim()) ?: throw ErrorUsuario("No existe una cuenta con ese correo")
        val codigo = "%06d".format(Random.nextInt(1_000_000))
        dao.actualizar(
            usuario.copy(
                codigoRecuperacion = codigo,
                codigoExpira = System.currentTimeMillis() + MINUTOS_CODIGO * 60_000L
            )
        )
    }

    /** Cambia la contraseña si el código es correcto y no venció. El código es de un solo uso. */
    suspend fun restablecer(email: String, codigo: String, nuevaPassword: String) {
        val usuario = dao.buscarPorEmail(email.trim()) ?: throw ErrorUsuario("No existe una cuenta con ese correo")
        val vigente = usuario.codigoExpira != null && usuario.codigoExpira > System.currentTimeMillis()
        if (usuario.codigoRecuperacion != codigo || !vigente) {
            throw ErrorUsuario("El código es incorrecto o ya venció")
        }
        dao.actualizar(
            usuario.copy(password = Seguridad.hash(nuevaPassword), codigoRecuperacion = null, codigoExpira = null)
        )
    }

    // ---------- Perfil ----------

    suspend fun buscar(id: Int): Usuario = dao.buscarPorId(id) ?: throw ErrorUsuario("La cuenta ya no existe")

    suspend fun actualizarPerfil(id: Int, nombre: String, telefono: String): Usuario {
        val actualizado = buscar(id).copy(nombre = nombre.trim(), telefono = telefono.trim().ifBlank { null })
        dao.actualizar(actualizado)
        return actualizado
    }

    suspend fun cambiarPassword(id: Int, actual: String, nueva: String) {
        val usuario = buscar(id)
        if (usuario.password != Seguridad.hash(actual)) throw ErrorUsuario("La contraseña actual no es correcta")
        dao.actualizar(usuario.copy(password = Seguridad.hash(nueva)))
    }

    // ---------- Administración (rol ADMINISTRADOR) ----------

    fun pendientes(): Flow<List<Usuario>> = dao.pendientes()

    fun aprobados(): Flow<List<Usuario>> = dao.aprobados()

    /** Cuentas que pidieron recuperar su contraseña (con el código que el admin les entrega). */
    fun solicitudesRecuperacion(): Flow<List<Usuario>> = dao.conCodigoRecuperacion()

    /** Aprueba o edita una cuenta: rol, sucursal (obligatoria para ENCARGADO) y si queda activa.
     *  Al guardar, la cuenta queda aprobada (sale de "pendientes" aunque se deje desactivada). */
    suspend fun asignarAcceso(id: Int, rol: Rol, sucursalId: Int?, activo: Boolean) {
        if (rol == Rol.ENCARGADO && sucursalId == null) throw ErrorUsuario("El encargado necesita una sucursal")
        val usuario = buscar(id)
        dao.actualizar(
            usuario.copy(
                rol = rol,
                sucursalId = if (rol == Rol.ENCARGADO) sucursalId else null,
                aprobado = true,
                activo = activo
            )
        )
    }

    suspend fun eliminar(id: Int) {
        dao.eliminar(buscar(id))
    }
}
