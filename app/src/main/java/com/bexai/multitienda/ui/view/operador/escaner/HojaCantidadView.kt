package com.bexai.multitienda.ui.view.operador.escaner

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material.icons.outlined.Inventory2
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.bexai.multitienda.model.TipoMovimiento
import com.bexai.multitienda.ui.theme.Azul
import com.bexai.multitienda.ui.theme.AzulOscuro
import com.bexai.multitienda.ui.theme.AzulSuave
import com.bexai.multitienda.ui.theme.Peligro
import com.bexai.multitienda.ui.theme.PeligroSuave
import com.bexai.multitienda.ui.theme.SuperficieVariante
import com.bexai.multitienda.ui.theme.TextoPrincipal
import com.bexai.multitienda.ui.theme.TextoSecundario
import androidx.lifecycle.viewmodel.compose.viewModel
import com.bexai.multitienda.viewmodel.formularios.CantidadFormViewModel
import com.bexai.multitienda.data.repository.InfoExterna
import com.bexai.multitienda.viewmodel.operador.HojaCantidad
import com.bexai.multitienda.viewmodel.operador.InfoProductoViewModel

private const val MAXIMO_MOTIVO = CantidadFormViewModel.MAXIMO_MOTIVO
private const val OTRO = CantidadFormViewModel.OTRO
private val MOTIVOS_AJUSTE = CantidadFormViewModel.MOTIVOS_AJUSTE

/**
 * Hoja inferior para escribir una cantidad.
 * - Cambiar cantidad (Entrada/Salida): la cantidad es cuántas unidades se mueven.
 * - Ajuste: la cantidad es el total real y además exige un motivo.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HojaCantidadView(
    hoja: HojaCantidad,
    onCerrar: () -> Unit,
    onDescartar: () -> Unit,
    onGuardar: (cantidad: Int, motivo: String) -> Unit
) {
    val vm: CantidadFormViewModel = viewModel()
    vm.iniciar(remember { Any() }, hoja)
    val form by vm.estado.collectAsState()
    // Datos públicos del producto desde la API externa Open Food Facts
    val infoVm: InfoProductoViewModel = viewModel()
    infoVm.cargar(hoja.productoId)
    val infoExterna by infoVm.uiState.collectAsState()
    val texto = form.texto
    val opcion = form.opcion
    val motivoOtro = form.motivoOtro
    val motivo = form.motivo

    val cantidad = form.cantidad
    val signo = if (hoja.tipo == TipoMovimiento.ENTRADA) 1 else -1
    val esSalida = !hoja.esAjuste && hoja.tipo == TipoMovimiento.SALIDA
    val usaDiferencia = hoja.esConteo || hoja.esRecepcion   // se compara con lo del sistema / lo esperado
    val minimo = form.minimo
    val maximo = form.maximo
    val cantidadValida = form.cantidadValida
    val motivoValido = form.motivoValido
    val resultado = if (hoja.esAjuste) cantidad else hoja.stockBase + signo * cantidad
    val diferencia = cantidad - hoja.stockBase   // solo para Conteo
    val textoDiferencia = when {
        diferencia == 0 -> "sin diferencia"
        diferencia > 0 -> "+$diferencia"
        else -> "−${-diferencia}"
    }

    val titulo = when {
        hoja.esRecepcion -> "Recepción: cuántas llegaron"
        hoja.esConteo -> "Conteo: escribe lo contado"
        hoja.esAjuste -> "Ajuste: escribe el total real"
        hoja.tipo == TipoMovimiento.ENTRADA -> "Cambiar cantidad · Entrada"
        else -> "Cambiar cantidad · Salida"
    }

    ModalBottomSheet(
        onDismissRequest = onCerrar,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        containerColor = Color.White
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .navigationBarsPadding()
                .imePadding()
                .padding(start = 20.dp, end = 20.dp, bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // Título y botón cerrar
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    titulo,
                    modifier = Modifier.weight(1f),
                    fontSize = 22.sp,
                    fontWeight = FontWeight.Bold,
                    color = TextoPrincipal
                )
                IconButton(
                    onClick = onCerrar,
                    modifier = Modifier.background(SuperficieVariante, CircleShape)
                ) { Icon(Icons.Default.Close, contentDescription = "Cerrar", tint = TextoPrincipal) }
            }

            // Producto
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    Modifier.size(56.dp).background(AzulSuave, RoundedCornerShape(16.dp)),
                    contentAlignment = Alignment.Center
                ) { Icon(Icons.Outlined.Inventory2, null, tint = AzulOscuro) }
                Spacer(Modifier.width(16.dp))
                Column {
                    Text(hoja.nombre, fontSize = 18.sp, fontWeight = FontWeight.Bold, color = TextoPrincipal)
                    Text(
                        when {
                            hoja.esRecepcion -> "Esperadas ${hoja.stockBase}"
                            hoja.esConteo -> "Sistema ${hoja.stockBase}"
                            hoja.esAjuste -> "Stock actual ${hoja.stockBase}"
                            else -> "Stock inicial ${hoja.stockBase}"
                        },
                        color = TextoSecundario
                    )
                }
            }

            // Datos del producto desde la API pública Open Food Facts (solo si existe allá)
            infoExterna.info?.let { TarjetaOpenFood(it) }

            // Contador − [cantidad] +
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                BotonContador(Icons.Default.Remove, "Restar", SuperficieVariante, TextoPrincipal) { vm.restar() }
                OutlinedTextField(
                    value = texto,
                    onValueChange = vm::onTextoChange,
                    modifier = Modifier.weight(1f),
                    singleLine = true,
                    textStyle = TextStyle(
                        fontSize = 32.sp,
                        fontWeight = FontWeight.Bold,
                        textAlign = TextAlign.Center,
                        color = TextoPrincipal
                    ),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    shape = RoundedCornerShape(20.dp)
                )
                BotonContador(Icons.Default.Add, "Sumar", Azul, Color.White) { vm.sumar() }
            }

            // Atajos
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                listOf(6, 12, 24, 48).forEach { atajo ->
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .background(SuperficieVariante, RoundedCornerShape(20.dp))
                            .clickable { vm.usarAtajo(atajo) }
                            .padding(vertical = 14.dp),
                        contentAlignment = Alignment.Center
                    ) { Text("$atajo", fontWeight = FontWeight.Bold, fontSize = 18.sp, color = TextoPrincipal) }
                }
            }

            // Resultado
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(AzulSuave.copy(alpha = 0.6f), RoundedCornerShape(14.dp))
                    .padding(horizontal = 16.dp, vertical = 14.dp),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    when {
                        hoja.esRecepcion -> "Recibidas"
                        hoja.esConteo -> "Contado"
                        hoja.esAjuste -> "Nuevo total"
                        else -> "Stock resultante"
                    },
                    color = AzulOscuro, fontWeight = FontWeight.Bold
                )
                Text(
                    if (usaDiferencia) "${hoja.stockBase} → $cantidad ($textoDiferencia)"
                    else "${hoja.stockBase} → $resultado",
                    color = AzulOscuro, fontWeight = FontWeight.Bold
                )
            }

            if (!cantidadValida) {
                Text(
                    if (esSalida) "Máximo $maximo (stock disponible)" else "Ingresa una cantidad entre $minimo y $maximo",
                    color = Peligro
                )
            }

            // Motivo (solo ajuste)
            if (hoja.esAjuste) {
                Row {
                    Text("¿Por qué ajustas? ", fontWeight = FontWeight.Bold, fontSize = 18.sp, color = TextoPrincipal)
                    Text("*", fontWeight = FontWeight.Bold, fontSize = 18.sp, color = Peligro)
                }
                // Botones de un toque, en 2 filas de 2
                MOTIVOS_AJUSTE.chunked(2).forEach { fila ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        fila.forEach { op ->
                            BotonMotivo(
                                texto = op,
                                seleccionado = opcion == op,
                                onClick = { vm.elegirOpcion(op) },
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                }
                if (opcion == OTRO) {
                    OutlinedTextField(
                        value = motivoOtro,
                        onValueChange = vm::onMotivoOtroChange,
                        modifier = Modifier.fillMaxWidth(),
                        placeholder = { Text("Escribe el motivo") },
                        singleLine = true,
                        shape = RoundedCornerShape(20.dp)
                    )
                    Text(
                        "Obligatorio · ${motivoOtro.length}/$MAXIMO_MOTIVO caracteres",
                        color = TextoSecundario
                    )
                }
            }

            // Descartar (rojo) y Guardar, lado a lado
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                OutlinedButton(
                    onClick = onDescartar,
                    modifier = Modifier.weight(1f).height(56.dp),
                    shape = RoundedCornerShape(20.dp),
                    border = BorderStroke(1.dp, Peligro),
                    colors = ButtonDefaults.outlinedButtonColors(
                        containerColor = PeligroSuave,
                        contentColor = Peligro
                    )
                ) { Text("Descartar", fontSize = 18.sp, fontWeight = FontWeight.Bold) }

                Button(
                    onClick = { onGuardar(cantidad, motivo) },
                    enabled = cantidadValida && motivoValido,
                    modifier = Modifier.weight(1f).height(56.dp),
                    shape = RoundedCornerShape(20.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = Azul)
                ) {
                    Text(
                        if (hoja.esAjuste) "Ajustar a $cantidad" else "Guardar $cantidad",
                        fontSize = 18.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }
    }
}

@Composable
private fun BotonContador(
    icono: ImageVector,
    descripcion: String,
    fondo: Color,
    colorIcono: Color,
    onClick: () -> Unit
) {
    Box(
        modifier = Modifier
            .size(width = 56.dp, height = 64.dp)
            .background(fondo, RoundedCornerShape(20.dp))
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center
    ) { Icon(icono, contentDescription = descripcion, tint = colorIcono) }
}

@Composable
private fun BotonMotivo(
    texto: String,
    seleccionado: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .background(if (seleccionado) Azul else SuperficieVariante, RoundedCornerShape(20.dp))
            .clickable(onClick = onClick)
            .padding(vertical = 14.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            texto,
            fontWeight = FontWeight.Bold,
            color = if (seleccionado) Color.White else TextoPrincipal
        )
    }
}

/** Datos públicos del producto obtenidos de Open Food Facts (API externa, no de nuestro backend). */
@Composable
private fun TarjetaOpenFood(info: InfoExterna) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .background(AzulSuave, RoundedCornerShape(16.dp))
            .padding(14.dp)
    ) {
        Text("Open Food Facts", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = AzulOscuro)
        Text(info.nombre, fontSize = 15.sp, fontWeight = FontWeight.SemiBold, color = TextoPrincipal)
        val detalle = listOf(info.marca, info.cantidad, if (info.nutriscore.isNotEmpty()) "Nutri-Score ${info.nutriscore}" else "")
            .filter { it.isNotEmpty() }
            .joinToString(" · ")
        if (detalle.isNotEmpty()) Text(detalle, fontSize = 13.sp, color = TextoSecundario)
    }
}
