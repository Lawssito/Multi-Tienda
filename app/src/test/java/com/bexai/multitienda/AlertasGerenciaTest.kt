package com.bexai.multitienda

import com.bexai.multitienda.model.Producto
import com.bexai.multitienda.model.StockSucursal
import com.bexai.multitienda.model.Sucursal
import com.bexai.multitienda.viewmodel.gerencia.TipoAlerta
import com.bexai.multitienda.viewmodel.gerencia.cantidadSugerida
import com.bexai.multitienda.viewmodel.gerencia.construirAlertasBase
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Componente 1: AlertasGerencia (lógica de las alertas que ve Gerencia).
 * Son funciones puras: reciben listas y devuelven alertas, sin Room ni Android.
 */
class AlertasGerenciaTest {

    private val sucursal = Sucursal(id = 1, nombre = "Sucursal Centro", direccion = "Calle 1")

    @Test
    fun `cantidadSugerida repone el doble del minimo menos el stock`() {
        // 10 * 2 - 4 = 16
        assertEquals(16, cantidadSugerida(stock = 4, minimo = 10))
    }

    @Test
    fun `stock bajo el minimo genera una alerta MINIMO`() {
        val productos = listOf(Producto(id = 1, nombre = "Leche", stock = 3, stockMinimo = 5))
        val stocks = listOf(StockSucursal(productoId = 1, sucursalId = 1, cantidad = 3))

        val alertas = construirAlertasBase(productos, stocks, listOf(sucursal), emptyList(), emptyList())

        assertEquals(1, alertas.size)
        assertEquals(TipoAlerta.MINIMO, alertas[0].tipo)
        assertTrue(alertas[0].clave.startsWith("MIN:"))
        assertEquals(7, alertas[0].cantidad) // 5 * 2 - 3
    }

    @Test
    fun `stock suficiente no genera alertas`() {
        val productos = listOf(Producto(id = 1, nombre = "Leche", stock = 10, stockMinimo = 5))
        val stocks = listOf(StockSucursal(productoId = 1, sucursalId = 1, cantidad = 10))

        val alertas = construirAlertasBase(productos, stocks, listOf(sucursal), emptyList(), emptyList())

        assertTrue(alertas.isEmpty())
    }

}
