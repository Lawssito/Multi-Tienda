package com.bexai.multitienda.ui.view.admin

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.bexai.multitienda.util.Validaciones
import com.bexai.multitienda.model.Rol
import com.bexai.multitienda.model.Sucursal
import com.bexai.multitienda.model.Usuario
import com.bexai.multitienda.ui.theme.AzulOscuro
import com.bexai.multitienda.ui.theme.AzulSuave
import com.bexai.multitienda.ui.theme.FondoPantalla
import com.bexai.multitienda.ui.theme.NaranjaFondo
import com.bexai.multitienda.ui.theme.NaranjaTexto
import com.bexai.multitienda.ui.theme.Peligro
import com.bexai.multitienda.ui.theme.PeligroSuave
import com.bexai.multitienda.ui.theme.Superficie
import com.bexai.multitienda.ui.theme.TextoPrincipal
import com.bexai.multitienda.ui.theme.TextoSecundario
import com.bexai.multitienda.viewmodel.admin.AdminViewModel

/**
 * Pantalla del administrador: aprobar cuentas nuevas y gestionar las existentes
 * (rol, sucursal del encargado, activar/desactivar y eliminar).
 */
@Composable
fun AdminUsuariosView(
    onPerfil: () -> Unit,
    onCerrarSesion: () -> Unit,
    viewModel: AdminViewModel = viewModel()
) {
    val pendientes by viewModel.pendientes.collectAsState()
    val aprobados by viewModel.aprobados.collectAsState()
    val sucursales by viewModel.sucursales.collectAsState()
    val solicitudes by viewModel.solicitudesRecuperacion.collectAsState()
    val mensaje by viewModel.mensaje.collectAsState()
    val cargando by viewModel.cargando.collectAsState()

    // Cuenta que se está aprobando o editando en el diálogo (null = diálogo cerrado)
    var editando by remember { mutableStateOf<Usuario?>(null) }
    var porEliminar by remember { mutableStateOf<Usuario?>(null) }

    LaunchedEffect(mensaje) {
        if (mensaje != null) {
            kotlinx.coroutines.delay(3_000)
            viewModel.limpiarMensaje()
        }
    }

    Column(modifier = Modifier.fillMaxSize().background(FondoPantalla).statusBarsPadding()) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(start = 20.dp, end = 8.dp, top = 12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text("Usuarios", fontSize = 30.sp, fontWeight = FontWeight.ExtraBold, color = TextoPrincipal)
                Text("Administrador", color = TextoSecundario)
            }
            // Vuelve a pedir al backend las cuentas y los códigos de recuperación
            IconButton(onClick = viewModel::actualizar, enabled = !cargando) {
                Icon(Icons.Filled.Refresh, contentDescription = "Actualizar")
            }
            IconButton(onClick = onPerfil) { Icon(Icons.Filled.Person, contentDescription = "Mi perfil") }
            IconButton(onClick = onCerrarSesion) { Icon(Icons.AutoMirrored.Filled.Logout, contentDescription = "Cerrar sesión") }
        }

        mensaje?.let {
            Text(
                it,
                color = AzulOscuro,
                modifier = Modifier.padding(horizontal = 20.dp, vertical = 6.dp)
                    .fillMaxWidth()
                    .background(AzulSuave, RoundedCornerShape(12.dp))
                    .padding(12.dp)
            )
        }

        LazyColumn(
            contentPadding = PaddingValues(20.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            if (solicitudes.isNotEmpty()) {
                item { Titulo("Solicitudes de recuperación (${solicitudes.size})") }
                items(solicitudes, key = { "r${it.id}" }) { u -> TarjetaRecuperacion(u) }
                item { Spacer(Modifier.padding(top = 6.dp)) }
            }

            item { Titulo("Pendientes de aprobación (${pendientes.size})") }
            if (pendientes.isEmpty()) {
                item { Text("No hay solicitudes nuevas.", color = TextoSecundario) }
            }
            items(pendientes, key = { "p${it.id}" }) { u ->
                TarjetaUsuario(u, sucursales, pendiente = true,
                    onPrincipal = { editando = u }, onEliminar = { porEliminar = u })
            }

            item { Spacer(Modifier.padding(top = 6.dp)); Titulo("Cuentas aprobadas (${aprobados.size})") }
            items(aprobados, key = { "a${it.id}" }) { u ->
                TarjetaUsuario(u, sucursales, pendiente = false,
                    onPrincipal = { editando = u },
                    onEliminar = if (u.id == viewModel.miId) null else ({ porEliminar = u }))
            }
        }
    }

    editando?.let { u ->
        DialogoAcceso(
            usuario = u,
            sucursales = sucursales,
            onCancelar = { editando = null },
            onGuardar = { rol, sucursalId, activo ->
                viewModel.guardarAcceso(u, rol, sucursalId, activo)
                editando = null
            }
        )
    }

    porEliminar?.let { u ->
        AlertDialog(
            onDismissRequest = { porEliminar = null },
            title = { Text(if (u.aprobado) "Eliminar cuenta" else "Rechazar solicitud") },
            text = { Text("¿Seguro que quieres eliminar la cuenta de ${u.nombre} (${u.email})?") },
            confirmButton = {
                TextButton(onClick = { viewModel.eliminar(u); porEliminar = null }) { Text("Eliminar", color = Peligro) }
            },
            dismissButton = { TextButton(onClick = { porEliminar = null }) { Text("Cancelar") } }
        )
    }
}

@Composable
private fun Titulo(texto: String) {
    Text(texto, fontSize = 18.sp, fontWeight = FontWeight.Bold, color = TextoPrincipal)
}

/** Fila de un usuario con su rol y los botones de aprobar/editar y eliminar. */
@Composable
private fun TarjetaUsuario(
    usuario: Usuario,
    sucursales: List<Sucursal>,
    pendiente: Boolean,
    onPrincipal: () -> Unit,
    onEliminar: (() -> Unit)?
) {
    Column(
        modifier = Modifier.fillMaxWidth().background(Superficie, RoundedCornerShape(18.dp)).padding(14.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Text(usuario.nombre, fontWeight = FontWeight.Bold, fontSize = 16.sp, color = TextoPrincipal)
        Text(usuario.email, color = TextoSecundario, fontSize = 14.sp)
        if (pendiente) {
            Etiqueta("Pendiente", NaranjaFondo, NaranjaTexto)
        } else {
            val sucursal = sucursales.firstOrNull { it.id == usuario.sucursalId }?.nombre
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                Etiqueta(nombreRol(usuario.rol) + (sucursal?.let { " · $it" } ?: ""), AzulSuave, AzulOscuro)
                if (!usuario.activo) Etiqueta("Desactivada", PeligroSuave, Peligro)
            }
        }
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Button(onClick = onPrincipal, shape = RoundedCornerShape(14.dp)) {
                Text(if (pendiente) "Aprobar" else "Editar")
            }
            if (onEliminar != null) {
                OutlinedButton(onClick = onEliminar, shape = RoundedCornerShape(14.dp)) {
                    Text(if (pendiente) "Rechazar" else "Eliminar", color = Peligro)
                }
            }
        }
    }
}

/** Usuario que pidió recuperar su contraseña: el admin le entrega este código. */
@Composable
private fun TarjetaRecuperacion(usuario: Usuario) {
    val minutos = (((usuario.codigoExpira ?: 0L) - System.currentTimeMillis()) / 60_000L).coerceAtLeast(0) + 1
    Column(
        modifier = Modifier.fillMaxWidth().background(Superficie, RoundedCornerShape(18.dp)).padding(14.dp),
        verticalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        Text(usuario.nombre, fontWeight = FontWeight.Bold, fontSize = 16.sp, color = TextoPrincipal)
        Text(usuario.email, color = TextoSecundario, fontSize = 14.sp)
        Text(usuario.codigoRecuperacion.orEmpty(), fontSize = 26.sp, fontWeight = FontWeight.ExtraBold, color = AzulOscuro)
        Text("Vence en $minutos min aprox.", color = TextoSecundario, fontSize = 13.sp)
    }
}

@Composable
private fun Etiqueta(texto: String, fondo: androidx.compose.ui.graphics.Color, color: androidx.compose.ui.graphics.Color) {
    Text(
        texto,
        color = color,
        fontSize = 13.sp,
        fontWeight = FontWeight.SemiBold,
        modifier = Modifier.background(fondo, RoundedCornerShape(10.dp)).padding(horizontal = 10.dp, vertical = 4.dp)
    )
}

/** Diálogo para elegir rol, sucursal (solo encargado) y si la cuenta queda activa. */
@Composable
private fun DialogoAcceso(
    usuario: Usuario,
    sucursales: List<Sucursal>,
    onCancelar: () -> Unit,
    onGuardar: (Rol, Int?, Boolean) -> Unit
) {
    var rol by remember { mutableStateOf(usuario.rol) }
    var sucursalId by remember { mutableStateOf(usuario.sucursalId) }
    // Pendiente: se aprueba activa por defecto. Ya aprobada: parte con su estado actual.
    var activo by remember { mutableStateOf(if (usuario.aprobado) usuario.activo else true) }
    val faltaSucursal = Validaciones.faltaSucursal(rol, sucursalId)

    AlertDialog(
        onDismissRequest = onCancelar,
        title = { Text(if (usuario.aprobado) "Editar acceso" else "Aprobar cuenta") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(usuario.nombre, fontWeight = FontWeight.Bold)
                Text("Rol", fontWeight = FontWeight.SemiBold, modifier = Modifier.padding(top = 8.dp))
                Rol.entries.forEach { opcion ->
                    FilaOpcion(nombreRol(opcion), seleccionada = rol == opcion) { rol = opcion }
                }
                if (rol == Rol.ENCARGADO) {
                    Text("Sucursal del encargado", fontWeight = FontWeight.SemiBold, modifier = Modifier.padding(top = 8.dp))
                    sucursales.forEach { s ->
                        FilaOpcion(s.nombre, seleccionada = sucursalId == s.id) { sucursalId = s.id }
                    }
                    if (faltaSucursal) Text("Elige una sucursal", color = Peligro, fontSize = 13.sp)
                }
                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(top = 8.dp)) {
                    Text("Cuenta activa", modifier = Modifier.weight(1f))
                    Switch(checked = activo, onCheckedChange = { activo = it })
                }
            }
        },
        confirmButton = {
            TextButton(onClick = { onGuardar(rol, sucursalId, activo) }, enabled = !faltaSucursal) { Text("Guardar") }
        },
        dismissButton = { TextButton(onClick = onCancelar) { Text("Cancelar") } }
    )
}

@Composable
private fun FilaOpcion(texto: String, seleccionada: Boolean, onClick: () -> Unit) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier.fillMaxWidth().clickable(onClick = onClick)
    ) {
        RadioButton(selected = seleccionada, onClick = onClick)
        Text(texto)
    }
}

private fun nombreRol(rol: Rol): String = when (rol) {
    Rol.OPERADOR -> "Operador"
    Rol.ENCARGADO -> "Encargado"
    Rol.GERENCIA -> "Gerencia"
    Rol.ADMINISTRADOR -> "Administrador"
}
