package com.bexai.multitienda

import com.bexai.multitienda.util.Validaciones
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Componente 4: Validaciones (todas las reglas de los formularios en un solo lugar).
 *
 * No necesita mocks: son funciones puras, así que se prueban llamándolas con distintos datos.
 */
class ValidacionesTest {

    @Test
    fun `la cantidad solo acepta digitos y un maximo de 9999`() {
        assertEquals("1234", Validaciones.soloDigitos("1a2b3c4"))
        assertEquals("9999", Validaciones.soloDigitos("99999"))   // se corta en 4 dígitos
        assertTrue(Validaciones.cantidadValida("9999"))
        assertFalse(Validaciones.cantidadValida("0"))
        assertFalse(Validaciones.cantidadValida(""))
    }

    @Test
    fun `la cantidad sugerida completa el doble del minimo y el stock minimo se valida`() {
        assertEquals(8, Validaciones.cantidadSugerida(stock = 2, minimo = 5))   // 5 * 2 - 2
        assertEquals(1, Validaciones.cantidadSugerida(stock = 50, minimo = 5))  // nunca baja de 1
        assertEquals(5, Validaciones.stockMinimo("5"))
        assertNull(Validaciones.stockMinimo("10000"))
        assertNull(Validaciones.stockMinimo("abc"))
    }

    @Test
    fun `el codigo manual acepta producto de 8 a 13 digitos y caja solo cuando se permite`() {
        assertTrue(Validaciones.codigoManualValido("7800000000016", permiteCaja = false))
        assertFalse(Validaciones.codigoManualValido("1234", permiteCaja = false))
        assertFalse(Validaciones.codigoManualValido("DSP-0042", permiteCaja = false))
        assertTrue(Validaciones.codigoManualValido("DSP-0042", permiteCaja = true))
        assertTrue(Validaciones.esCodigoCaja("DSP-0042", permiteCaja = true))
    }
}
