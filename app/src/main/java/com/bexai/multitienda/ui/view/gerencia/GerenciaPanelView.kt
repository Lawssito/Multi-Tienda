package com.bexai.multitienda.ui.view.gerencia

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavHostController
import com.bexai.multitienda.ui.navigation.Ruta
import com.bexai.multitienda.ui.theme.Azul
import com.bexai.multitienda.ui.theme.FondoPantalla
import com.bexai.multitienda.ui.theme.Peligro
import com.bexai.multitienda.ui.theme.PeligroSuave
import com.bexai.multitienda.ui.theme.Rojo
import com.bexai.multitienda.ui.theme.TextoPrincipal
import com.bexai.multitienda.ui.theme.TextoSecundario
import com.bexai.multitienda.viewmodel.gerencia.GerenciaViewModel


/**
 * Panel general (mockup "Panel"): stock total de la red, alertas activas, movimientos del
 * período y stock por ubicación con acceso a Administrar tiendas.
 */
@Composable
fun GerenciaPanelView(
    navController: NavHostController,
    modifier: Modifier = Modifier,
    viewModel: GerenciaViewModel = viewModel()
) {
    val estado by viewModel.panelUi.collectAsState()
    // Datos que solo usa el reporte PDF de mermas (el filtrado lo hace exportarMermasPdf)
    val productos by viewModel.productos.collectAsState()
    val tiendas by viewModel.tiendas.collectAsState()
    val historial by viewModel.historialMovimientos.collectAsState()
    val incidencias by viewModel.incidenciasCajas.collectAsState()
    val contexto = LocalContext.current

    var menu by remember { mutableStateOf(false) }   // menú de período abierto (solo visual)

    val periodo = estado.periodo
    val ubicaciones = estado.ubicaciones
    val maximo = estado.maximoUbicacion

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(FondoPantalla)
            .statusBarsPadding()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp, vertical = 16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column {
                Text("Gerencia", fontSize = 15.sp, color = TextoSecundario)
                Text("Panel general", fontSize = 32.sp, fontWeight = FontWeight.ExtraBold, color = TextoPrincipal)
            }
            Box {
                Text(
                    "$periodo ▾", fontSize = 16.sp, fontWeight = FontWeight.Bold, color = TextoPrincipal,
                    modifier = Modifier
                        .background(Color.White, RoundedCornerShape(24.dp))
                        .clickable { menu = true }
                        .padding(horizontal = 20.dp, vertical = 12.dp)
                )
                DropdownMenu(expanded = menu, onDismissRequest = { menu = false }) {
                    listOf("Hoy", "7 días", "30 días").forEach { op ->
                        DropdownMenuItem(text = { Text(op) }, onClick = { viewModel.onPeriodoChange(op); menu = false })
                    }
                }
            }
        }

        Column(
            modifier = Modifier.fillMaxWidth().background(Azul, RoundedCornerShape(28.dp)).padding(24.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Text("Stock total en la red", fontSize = 16.sp, color = Color.White.copy(alpha = 0.85f))
            Text("%,d".format(estado.stockTotal).replace(',', '.'), fontSize = 48.sp, fontWeight = FontWeight.ExtraBold, color = Color.White)
            Text("unidades · ${estado.cantidadTiendas} ubicaciones", fontSize = 15.sp, color = Color.White.copy(alpha = 0.85f))
        }

        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            Column(
                modifier = Modifier.weight(1f).background(PeligroSuave, RoundedCornerShape(24.dp)).padding(18.dp),
                verticalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                Text("Alertas activas", fontSize = 15.sp, fontWeight = FontWeight.SemiBold, color = Peligro)
                Text("${estado.alertasActivas}", fontSize = 36.sp, fontWeight = FontWeight.ExtraBold, color = Rojo)
                Text("${estado.alertasCriticas} críticas", fontSize = 15.sp, color = Peligro)
            }
            Column(
                modifier = Modifier.weight(1f).background(Color.White, RoundedCornerShape(24.dp)).padding(18.dp),
                verticalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                Text("Movimientos ${if (periodo == "Hoy") "hoy" else periodo}", fontSize = 15.sp, fontWeight = FontWeight.SemiBold, color = TextoSecundario)
                Text("${estado.movimientosPeriodo}", fontSize = 36.sp, fontWeight = FontWeight.ExtraBold, color = TextoPrincipal)
                Text(
                    "${estado.entradasPeriodo} entradas · ${estado.salidasPeriodo} salidas",
                    fontSize = 14.sp, color = TextoSecundario
                )
            }
        }

        Column(
            modifier = Modifier.fillMaxWidth().background(Color.White, RoundedCornerShape(24.dp)).padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("Stock por ubicación", fontSize = 19.sp, fontWeight = FontWeight.ExtraBold, color = TextoPrincipal)
                Text(
                    "Administrar tiendas", fontSize = 15.sp, fontWeight = FontWeight.Bold, color = Azul,
                    modifier = Modifier
                        .offset(x = 8.dp)
                        .clickable { navController.navigate(Ruta.GerenciaGestionTiendas.ruta) }
                )
            }
            if (ubicaciones.isEmpty()) Text("Sin sucursales.", fontSize = 15.sp, color = TextoSecundario)
            ubicaciones.forEach { u ->
                val inactiva = !u.sucursal.activa
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text(
                            u.sucursal.nombre + if (inactiva) " · inactiva" else "",
                            fontSize = 16.sp, fontWeight = FontWeight.SemiBold,
                            color = if (inactiva) TextoSecundario else TextoPrincipal
                        )
                        Text("${u.total}", fontSize = 16.sp, fontWeight = FontWeight.Bold, color = if (inactiva) TextoSecundario else TextoPrincipal)
                    }
                    Box(modifier = Modifier.fillMaxWidth().height(10.dp).background(Color(0xFFE9EDF3), RoundedCornerShape(5.dp))) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth((u.total.toFloat() / maximo).coerceIn(0.03f, 1f))
                                .height(10.dp)
                                .background(if (inactiva) Color(0xFF94A3B8) else Azul, RoundedCornerShape(5.dp))
                        )
                    }
                }
            }
        }

        Column(
            modifier = Modifier.fillMaxWidth().background(Color.White, RoundedCornerShape(24.dp)).padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Reporte del período elegido arriba (los PDF de Stock e Historial están en sus pantallas,
            // porque exportan lo que muestran sus filtros)
            Text("Reporte PDF", fontSize = 19.sp, fontWeight = FontWeight.ExtraBold, color = TextoPrincipal)
            FilaReporte("Mermas y pérdidas", "Ajustes y dañados · $periodo") {
                exportarMermasPdf(contexto, periodo, estado.desde, historial, incidencias, productos, tiendas)
            }
        }
    }
}


@Composable
private fun FilaReporte(titulo: String, detalle: String, onClick: () -> Unit) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(titulo, fontSize = 16.sp, fontWeight = FontWeight.SemiBold, color = TextoPrincipal)
            Text(detalle, fontSize = 13.sp, color = TextoSecundario)
        }
        BotonPdf(onClick)
    }
}
