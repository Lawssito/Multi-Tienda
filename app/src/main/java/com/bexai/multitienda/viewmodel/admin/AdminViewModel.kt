package com.bexai.multitienda.viewmodel.admin

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.bexai.multitienda.data.local.AppDatabase
import com.bexai.multitienda.data.repository.ErrorUsuario
import com.bexai.multitienda.data.repository.UsuarioRepository
import com.bexai.multitienda.data.sesion.SesionUsuario
import com.bexai.multitienda.model.Rol
import com.bexai.multitienda.model.Sucursal
import com.bexai.multitienda.model.Usuario
import com.bexai.multitienda.viewmodel.comun.MENSAJE_ERROR_GENERICO
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

/**
 * AdminViewModel: pantalla del administrador.
 * - [pendientes]: cuentas registradas que esperan aprobación.
 * - [aprobados]: cuentas aprobadas, activas o desactivadas (se puede cambiar rol, sucursal,
 *   activar/desactivar o eliminar).
 * Las listas vienen de Room como Flow, así se actualizan solas después de cada cambio.
 */
class AdminViewModel(app: Application) : AndroidViewModel(app) {
    private val db = AppDatabase.obtener(app)
    private val repository = UsuarioRepository(db.usuarioDao())

    val pendientes: StateFlow<List<Usuario>> = repository.pendientes()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val aprobados: StateFlow<List<Usuario>> = repository.aprobados()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    /** Solicitudes de recuperación con código vigente: el admin entrega el código al usuario. */
    val solicitudesRecuperacion: StateFlow<List<Usuario>> = repository.solicitudesRecuperacion()
        .map { lista -> lista.filter { (it.codigoExpira ?: 0L) > System.currentTimeMillis() } }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    /** Sucursales habilitadas, para asignar la del encargado. */
    val sucursales: StateFlow<List<Sucursal>> = db.sucursalDao().listar()
        .map { lista -> lista.filter { it.activa } }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    private val _mensaje = MutableStateFlow<String?>(null)
    val mensaje: StateFlow<String?> = _mensaje.asStateFlow()

    /** id del administrador logueado: no puede eliminarse ni quitarse el acceso a sí mismo. */
    val miId: Int? get() = SesionUsuario.usuario.value?.id

    fun limpiarMensaje() {
        _mensaje.value = null
    }

    /** Aprueba o edita una cuenta: rol, sucursal (solo encargado) y si queda activa. */
    fun guardarAcceso(usuario: Usuario, rol: Rol, sucursalId: Int?, activo: Boolean) {
        if (usuario.id == miId && (rol != Rol.ADMINISTRADOR || !activo)) {
            _mensaje.value = "No puedes quitarte el acceso de administrador a ti mismo"
            return
        }
        ejecutar("Cuenta de ${usuario.nombre} actualizada") {
            repository.asignarAcceso(usuario.id, rol, sucursalId, activo)
        }
    }

    /** Elimina la cuenta (sirve también para rechazar una solicitud pendiente). */
    fun eliminar(usuario: Usuario) {
        if (usuario.id == miId) {
            _mensaje.value = "No puedes eliminar tu propia cuenta"
            return
        }
        ejecutar("Cuenta de ${usuario.nombre} eliminada") { repository.eliminar(usuario.id) }
    }

    private fun ejecutar(exito: String, accion: suspend () -> Unit) {
        viewModelScope.launch {
            _mensaje.value = try {
                accion()
                exito
            } catch (e: ErrorUsuario) {
                e.message
            } catch (e: Exception) {
                MENSAJE_ERROR_GENERICO
            }
        }
    }
}
