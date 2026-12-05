package com.bexai.multitienda.ui.view.comun

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.bexai.multitienda.ui.components.CampoFormulario
import com.bexai.multitienda.ui.components.PantallaFormulario
import com.bexai.multitienda.ui.theme.Superficie
import com.bexai.multitienda.ui.theme.TextoPrincipal
import com.bexai.multitienda.ui.theme.TextoSecundario
import com.bexai.multitienda.viewmodel.comun.PerfilViewModel

/** Pantalla Perfil (todos los roles): editar nombre y teléfono, y cambiar la contraseña. */
@Composable
fun PerfilView(
    onVolver: () -> Unit,
    viewModel: PerfilViewModel = viewModel()
) {
    val estado by viewModel.uiState.collectAsState()

    PantallaFormulario(titulo = "Mi perfil", onVolver = onVolver) {
        Tarjeta {
            Text("Datos personales", fontWeight = FontWeight.Bold, fontSize = 18.sp, color = TextoPrincipal)
            Text(estado.email, color = TextoSecundario)
            CampoFormulario(estado.nombre, viewModel::onNombre, "Nombre", estado.errores["nombre"])
            CampoFormulario(estado.telefono, viewModel::onTelefono, "Teléfono (opcional)", estado.errores["telefono"], teclado = KeyboardType.Phone)
            estado.mensajeDatos?.let { Text(it, color = TextoSecundario) }
            Button(onClick = viewModel::guardarDatos, shape = RoundedCornerShape(18.dp), modifier = Modifier.fillMaxWidth().height(52.dp)) {
                Text("Guardar datos", fontWeight = FontWeight.Bold)
            }
        }

        Tarjeta {
            Text("Cambiar contraseña", fontWeight = FontWeight.Bold, fontSize = 18.sp, color = TextoPrincipal)
            CampoFormulario(estado.actual, viewModel::onActual, "Contraseña actual", estado.errores["actual"], esPassword = true)
            CampoFormulario(estado.nueva, viewModel::onNueva, "Nueva contraseña (mínimo 8)", estado.errores["nueva"], esPassword = true)
            CampoFormulario(estado.confirmar, viewModel::onConfirmar, "Repetir nueva contraseña", estado.errores["confirmar"], esPassword = true)
            estado.mensajePassword?.let { Text(it, color = TextoSecundario) }
            Button(onClick = viewModel::cambiarPassword, shape = RoundedCornerShape(18.dp), modifier = Modifier.fillMaxWidth().height(52.dp)) {
                Text("Cambiar contraseña", fontWeight = FontWeight.Bold)
            }
        }
    }
}

/** Contenedor blanco con bordes redondeados para agrupar cada sección. */
@Composable
private fun Tarjeta(contenido: @Composable ColumnScope.() -> Unit) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .background(Superficie, RoundedCornerShape(22.dp))
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
        content = contenido
    )
}
