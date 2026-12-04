package com.bexai.multitienda

import com.bexai.multitienda.viewmodel.gerencia.AlertaItem
import com.bexai.multitienda.viewmodel.gerencia.TipoAlerta
import com.bexai.multitienda.viewmodel.gerencia.cantidadSugerida
import com.bexai.multitienda.viewmodel.gerencia.construirAlertasBase
import com.bexai.multitienda.model.Producto
import com.bexai.multitienda.model.StockSucursal
import com.bexai.multitienda.model.Sucursal
import com.bexai.multitienda.model.DescalceConteo
import com.bexai.multitienda.model.Reposicion
import org.junit.Test

import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertTrue

/**
 * Pruebas unitarias puras para AlertasGerencia.
 * 
 * Las funciones están marcadas como `internal` en AlertasGerencia.kt, por lo que
 * son accesibles desde el mismo módulo de prueba.
 */
class AlertasGerenciaTest {

    // ---------- cantidadSugerida (función interna en AlertasGerencia.kt) ----------

    @Test
    fun `dado stock 4 y mínimo 10, cantidadSugerida es 16`() {
        // stock 4, mínimo 10 => 10*2 - 4 = 16
        assertEquals(16, cantidadSugerida(4, 10))
    }

    @Test
    fun `dado stock 3 y mínimo 12, cantidadSugerida es 21`() {
        // stock 3, mínimo 12 => 12*2 - 3 = 21
        assertEquals(21, cantidadSugerida(3, 12))
    }

    @Test
    fun `dado stock 0 y mínimo 20, cantidadSugerida es 40`() {
        // stock 0, mínimo 20 => 20*2 - 0 = 40
        assertEquals(40, cantidadSugerida(0, 20))
    }

    @Test
    fun `dado stock 48 y mínimo 20, cantidadSugerida es 1`() {
        // stock 48, mínimo 20 => 20*2 - 48 = -8, coerceAtLeast(1) => 1
        assertEquals(1, cantidadSugerida(48, 20))
    }

    @Test
    fun `dado stock 10 y mínimo 10, cantidadSugerida es 10`() {
        // stock 10, mínimo 10 => 10*2 - 10 = 10
        assertEquals(10, cantidadSugerida(10, 10))
    }

    @Test
    fun `dado stock 1 y mínimo 1, cantidadSugerida es 1`() {
        // stock 1, mínimo 1 => 1*2 - 1 = 1
        assertEquals(1, cantidadSugerida(1, 1))
    }

    // ---------- Construir alertas base ----------

    @Test
    fun `dado stocks bajo mínimo, genera alerta MINIMO`() {
        // ARRANGE
        val productos = listOf(
            Producto(id = 1, nombre = "Producto A", stock = 3, stockMinimo = 5)
        )
        val stocks = listOf(
            StockSucursal(productoId = 1, sucursalId = 1, cantidad = 3)  // 3 < 5
        )
        val tiendas = listOf(
            Sucursal(id = 1, nombre = "Sucursal A", direccion = "Direccion A", activa = true, fechaCreacion = java.util.Date())
        )
        val reposiciones = emptyList<Reposicion>()
        val descalces = emptyList<DescalceConteo>()

        // ACT
        val alertas = construirAlertasBase(productos, stocks, tiendas, reposiciones, descalces)

        // ASSERT
        assertNotNull(alertas)
        assertTrue(alertas.isNotEmpty())
        assertEquals(1, alertas.size)
        assertEquals(TipoAlerta.MINIMO, alertas[0].tipo)
        // La alerta debe comenzar con "MIN:"
        assertTrue(alertas[0].clave.startsWith("MIN:"))
    }

    @Test
    fun `dado stocks con suficiente cantidad, no genera alertas`() {
        // ARRANGE
        val productos = listOf(
            Producto(id = 1, nombre = "Producto A", stock = 10, stockMinimo = 5)
        )
        val stocks = listOf(
            StockSucursal(productoId = 1, sucursalId = 1, cantidad = 10)  // 10 >= 5
        )
        val tiendas = listOf(
            Sucursal(id = 1, nombre = "Sucursal A", direccion = "Direccion A", activa = true, fechaCreacion = java.util.Date())
        )
        val reposiciones = emptyList<Reposicion>()
        val descalces = emptyList<DescalceConteo>()

        // ACT
        val alertas = construirAlertasBase(productos, stocks, tiendas, reposiciones, descalces)

        // ASSERT
        assertTrue(alertas.isEmpty())
    }

    @Test
    fun `dado descalces, genera alerta DESCALCE`() {
        // ARRANGE
        val productos = emptyList<Producto>()
        val stocks = emptyList<StockSucursal>()
        val tiendas = listOf(
            Sucursal(id = 1, nombre = "Sucursal A", direccion = "Direccion A", activa = true, fechaCreacion = java.util.Date())
        )
        val reposiciones = emptyList<Reposicion>()
        val descalces = listOf(
            DescalceConteo(
                conteoId = 1,
                sucursalId = 1,
                productoId = 1,
                nombre = "Producto A",
                sistema = 5,
                contado = 8,
                fecha = System.currentTimeMillis()
            )
        )

        // ACT
        val alertas = construirAlertasBase(productos, stocks, tiendas, reposiciones, descalces)

        // ASSERT
        assertEquals(1, alertas.size)
        // La diferencia es 8 - 5 = 3, con signo +
        assertTrue(alertas[0].detalle.contains("+3"))
        assertEquals(TipoAlerta.DESCALCE, alertas[0].tipo)
    }
}
