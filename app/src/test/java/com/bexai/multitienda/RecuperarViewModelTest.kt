package com.bexai.multitienda

import android.app.Application
import com.bexai.multitienda.data.repository.UsuarioRepository
import com.bexai.multitienda.viewmodel.comun.RecuperarViewModel
import io.mockk.Runs
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.just
import io.mockk.mockk
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.setMain
import org.junit.rules.TestWatcher
import org.junit.runner.Description

/**
 * Componente 3: RecuperarViewModel (recuperar contraseña en dos pasos: pedir código y restablecer).
 * Se MOCKEA UsuarioRepository, igual que en RegistroViewModelTest.
 */
@OptIn(ExperimentalCoroutinesApi::class)
class RecuperarViewModelTest {

    // Regla de JUnit: reemplaza Dispatchers.Main (que no existe en la JVM de las pruebas) por un
    // dispatcher de prueba, así `viewModelScope.launch { ... }` se ejecuta al instante.
    @get:Rule
    val reglaDispatcher: TestWatcher = object : TestWatcher() {
        override fun starting(description: Description) = Dispatchers.setMain(UnconfinedTestDispatcher())
        override fun finished(description: Description) = Dispatchers.resetMain()
    }

    private val repositorio: UsuarioRepository = mockk()
    private lateinit var viewModel: RecuperarViewModel

    @Before
    fun setUp() {
        viewModel = RecuperarViewModel(mockk<Application>(relaxed = true), repositorio)
    }

    @Test
    fun `pedir codigo con correo invalido no llama al repositorio`() {
        viewModel.onEmail("correo-invalido")

        viewModel.pedirCodigo()

        assertEquals("Correo inválido", viewModel.uiState.value.errores["email"])
        assertFalse(viewModel.uiState.value.codigoEnviado)
        coVerify(exactly = 0) { repositorio.solicitarCodigo(any()) }
    }

    @Test
    fun `pedir codigo con correo valido avanza al segundo paso`() {
        coEvery { repositorio.solicitarCodigo(any()) } just Runs
        viewModel.onEmail("ana@correo.cl")

        viewModel.pedirCodigo()

        assertTrue(viewModel.uiState.value.codigoEnviado)
        coVerify(exactly = 1) { repositorio.solicitarCodigo("ana@correo.cl") }
    }

    @Test
    fun `restablecer con datos validos cambia la contrasena`() {
        coEvery { repositorio.restablecer(any(), any(), any()) } just Runs
        viewModel.onEmail("ana@correo.cl")
        viewModel.onCodigo("123456")
        viewModel.onNueva("clave1234")
        viewModel.onConfirmar("clave1234")

        viewModel.restablecer()

        assertTrue(viewModel.uiState.value.restablecida)
        coVerify(exactly = 1) { repositorio.restablecer("ana@correo.cl", "123456", "clave1234") }
    }

}
