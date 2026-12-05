package com.bexai.multitienda.ui.view.comun

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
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
import com.bexai.multitienda.ui.theme.Exito
import com.bexai.multitienda.ui.theme.TextoSecundario
import com.bexai.multitienda.ui.theme.VerdeFondo
import com.bexai.multitienda.viewmodel.comun.RegistroViewModel

/**
 * Pantalla "Crear cuenta". Al registrarse la cuenta queda pendiente: un administrador
 * debe aprobarla y asignarle un rol antes de poder iniciar sesión.
 */
@Composable
fun RegistroView(
    onVolver: () -> Unit,
    viewModel: RegistroViewModel = viewModel()
) {
    val estado by viewModel.uiState.collectAsState()

    PantallaFormulario(titulo = "Crear cuenta", onVolver = onVolver) {
        if (estado.registrado) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(VerdeFondo, RoundedCornerShape(18.dp))
                    .padding(16.dp)
            ) {
                Text("¡Cuenta creada!", fontWeight = FontWeight.Bold, fontSize = 18.sp, color = Exito)
                Text("Un administrador debe aprobarla y asignarte un rol. Luego podrás iniciar sesión.")
            }
            Button(onClick = onVolver, shape = RoundedCornerShape(18.dp), modifier = Modifier.fillMaxWidth().height(56.dp)) {
                Text("Volver al inicio de sesión", fontWeight = FontWeight.Bold)
            }
        } else {
            Text("Completa tus datos. Un administrador aprobará tu cuenta.", color = TextoSecundario)
            CampoFormulario(estado.nombre, viewModel::onNombre, "Nombre completo", estado.errores["nombre"])
            CampoFormulario(estado.email, viewModel::onEmail, "Correo", estado.errores["email"], teclado = KeyboardType.Email)
            CampoFormulario(estado.telefono, viewModel::onTelefono, "Teléfono (opcional)", estado.errores["telefono"], teclado = KeyboardType.Phone)
            CampoFormulario(estado.password, viewModel::onPassword, "Contraseña (mínimo 8)", estado.errores["password"], esPassword = true)
            CampoFormulario(estado.confirmar, viewModel::onConfirmar, "Repetir contraseña", estado.errores["confirmar"], esPassword = true)

            estado.errorGeneral?.let { Text(it, color = MaterialTheme.colorScheme.error) }

            Button(
                onClick = viewModel::registrar,
                enabled = !estado.cargando,
                shape = RoundedCornerShape(18.dp),
                modifier = Modifier.fillMaxWidth().height(56.dp)
            ) {
                Text(if (estado.cargando) "Creando cuenta..." else "Crear cuenta", fontSize = 17.sp, fontWeight = FontWeight.Bold)
            }
        }
    }
}
