package com.bexai.multitienda.ui.navigation

import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavGraphBuilder
import androidx.navigation.NavHostController
import androidx.navigation.NavType
import androidx.navigation.compose.composable
import androidx.navigation.navArgument
import androidx.navigation.navigation
import com.bexai.multitienda.ui.view.comun.CuentaView
import com.bexai.multitienda.ui.view.encargado.AlertasEncargadoView
import com.bexai.multitienda.ui.view.encargado.DiferenciasStockView
import com.bexai.multitienda.ui.view.encargado.EncargadoHomeView
import com.bexai.multitienda.ui.view.encargado.RevisarRecepcionView
import com.bexai.multitienda.viewmodel.encargado.EncargadoViewModel

/**
 * Grafo de navegación del Encargado: Stock, Diferencias, Alertas, revisar una recepción de caja
 * y Cuenta. Las pestañas principales van dentro de ConBarraEncargado. El encargado no elige
 * sucursal: trabaja en la que tiene asignada (LoginViewModel la fija en SesionSucursal).
 */
fun NavGraphBuilder.encargadoNavGraph(navController: NavHostController) {
    navigation(
        startDestination = Ruta.EncargadoInicio.ruta,
        route = Ruta.GRAFO_ENCARGADO
    ) {
        // ---------- Stock (pantalla de inicio del encargado) ----------
        composable(Ruta.EncargadoInicio.ruta) {
            ConBarraEncargado(navController) { padding ->
                EncargadoHomeView(modifier = Modifier.padding(padding))
            }
        }
        // ---------- Diferencias del último conteo ----------
        composable(Ruta.EncargadoDiferencias.ruta) {
            ConBarraEncargado(navController) { padding ->
                DiferenciasStockView(modifier = Modifier.padding(padding))
            }
        }
        // ---------- Revisar una recepción de caja ----------
        composable(
            route = Ruta.EncargadoRevisarRecepcion.patron,
            arguments = listOf(navArgument("recepcionId") { type = NavType.IntType })
        ) { entrada ->
            val recepcionId = entrada.arguments?.getInt("recepcionId") ?: 0
            val viewModel: EncargadoViewModel = viewModel()
            val pendientes by viewModel.recepcionesPendientes.collectAsState()
            // remember: sin él se creaba un Flow nuevo (y una consulta nueva) en cada recomposición
            val lineas by remember(recepcionId) { viewModel.lineasRecepcion(recepcionId) }
                .collectAsState(initial = emptyList())
            RevisarRecepcionView(
                recepcion = pendientes.firstOrNull { it.id == recepcionId },
                lineas = lineas,
                onVolver = { navController.popBackStack() },
                onDecidir = { detalleId, decision -> viewModel.decidirLinea(detalleId, decision) },
                onMarcarRevisada = {
                    viewModel.marcarRecepcionRevisada(recepcionId) { ok -> if (ok) navController.popBackStack() }
                }
            )
        }
        // ---------- Alertas ----------
        composable(Ruta.EncargadoAlertas.ruta) {
            ConBarraEncargado(navController) { padding ->
                AlertasEncargadoView(navController, Modifier.padding(padding))
            }
        }
        // ---------- Cuenta ----------
        composable(Ruta.EncargadoCuenta.ruta) {
            val viewModel: EncargadoViewModel = viewModel()
            val sucursales by viewModel.sucursales.collectAsState()
            val selId by viewModel.sucursalSeleccionadaId.collectAsState()
            ConBarraEncargado(navController) { padding ->
                CuentaView(
                    iniciales = "EN",
                    rol = "Encargado",
                    sucursal = sucursales.firstOrNull { it.id == selId }?.nombre,
                    onCerrarSesion = {
                        navController.navigate(Ruta.Login.ruta) { popUpTo(0) { inclusive = true } }
                    },
                    onEditarPerfil = { navController.navigate(Ruta.Perfil.ruta) },
                    modifier = Modifier.padding(padding)
                )
            }
        }
    }
}
