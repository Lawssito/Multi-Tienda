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
import com.bexai.multitienda.ui.theme.AzulOscuro
import com.bexai.multitienda.ui.theme.AzulSuave
import com.bexai.multitienda.ui.theme.Exito
import com.bexai.multitienda.ui.theme.TextoSecundario
import com.bexai.multitienda.ui.theme.VerdeFondo
import com.bexai.multitienda.viewmodel.comun.RecuperarViewModel

/**
 * Recuperar contraseña en dos pasos:
 * 1. Se escribe el correo y se pide un código.
 * 2. Se escribe el código y la nueva contraseña.
 */
@Composable
fun RecuperarView(
    onVolver: () -> Unit,
    viewModel: RecuperarViewModel = viewModel()
) {
    val estado by viewModel.uiState.collectAsState()

    PantallaFormulario(titulo = "Recuperar contraseña", onVolver = onVolver) {
        when {
            estado.restablecida -> {
                Column(
                    modifier = Modifier.fillMaxWidth().background(VerdeFondo, RoundedCornerShape(18.dp)).padding(16.dp)
                ) {
                    Text("Contraseña actualizada", fontWeight = FontWeight.Bold, fontSize = 18.sp, color = Exito)
                    Text("Ya puedes iniciar sesión con tu nueva contraseña.")
                }
                Button(onClick = onVolver, shape = RoundedCornerShape(18.dp), modifier = Modifier.fillMaxWidth().height(56.dp)) {
                    Text("Ir a iniciar sesión", fontWeight = FontWeight.Bold)
                }
            }

            !estado.codigoEnviado -> {
                Text("Escribe el correo de tu cuenta. El administrador te entregará un código de 6 dígitos.", color = TextoSecundario)
                CampoFormulario(estado.email, viewModel::onEmail, "Correo", estado.errores["email"], teclado = KeyboardType.Email)
                estado.errorGeneral?.let { Text(it, color = MaterialTheme.colorScheme.error) }
                Button(
                    onClick = viewModel::pedirCodigo,
                    enabled = !estado.cargando,
                    shape = RoundedCornerShape(18.dp),
                    modifier = Modifier.fillMaxWidth().height(56.dp)
                ) {
                    Text(if (estado.cargando) "Enviando..." else "Pedir código", fontWeight = FontWeight.Bold)
                }
            }

            else -> {
                // El código no se muestra aquí: lo entrega el administrador (ver RecuperarViewModel)
                Column(
                    modifier = Modifier.fillMaxWidth().background(AzulSuave, RoundedCornerShape(18.dp)).padding(16.dp)
                ) {
                    Text("Código solicitado", fontWeight = FontWeight.Bold, color = AzulOscuro)
                    Text("Pide el código al administrador. Vence en 15 minutos.", color = AzulOscuro)
                }
                CampoFormulario(estado.codigo, viewModel::onCodigo, "Código de 6 dígitos", estado.errores["codigo"], teclado = KeyboardType.Number)
                CampoFormulario(estado.nueva, viewModel::onNueva, "Nueva contraseña (mínimo 8)", estado.errores["nueva"], esPassword = true)
                CampoFormulario(estado.confirmar, viewModel::onConfirmar, "Repetir nueva contraseña", estado.errores["confirmar"], esPassword = true)
                estado.errorGeneral?.let { Text(it, color = MaterialTheme.colorScheme.error) }
                Button(
                    onClick = viewModel::restablecer,
                    enabled = !estado.cargando,
                    shape = RoundedCornerShape(18.dp),
                    modifier = Modifier.fillMaxWidth().height(56.dp)
                ) {
                    Text(if (estado.cargando) "Guardando..." else "Cambiar contraseña", fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}
