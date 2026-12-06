package com.bexai.multitienda

import android.app.Application
import com.bexai.multitienda.data.repository.ErrorUsuario
import com.bexai.multitienda.data.repository.UsuarioRepository
import com.bexai.multitienda.viewmodel.comun.RegistroViewModel
import io.mockk.Runs
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.just
import io.mockk.mockk
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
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
 * Componente 2: RegistroViewModel (formulario de registro).
 *
 * Se MOCKEA UsuarioRepository: así la prueba no usa internet ni Room y solo revisa
 * las validaciones del formulario y cómo reacciona el estado ante el éxito o el error.
 */
@OptIn(ExperimentalCoroutinesApi::class)
class RegistroViewModelTest {

    // Regla de JUnit: reemplaza Dispatchers.Main (que no existe en la JVM de las pruebas) por un
    // dispatcher de prueba, así `viewModelScope.launch { ... }` se ejecuta al instante.
    @get:Rule
    val reglaDispatcher: TestWatcher = object : TestWatcher() {
        override fun starting(description: Description) = Dispatchers.setMain(UnconfinedTestDispatcher())
        override fun finished(description: Description) = Dispatchers.resetMain()
    }

    private val repositorio: UsuarioRepository = mockk()
    private lateinit var viewModel: RegistroViewModel

    @Before
    fun setUp() {
        viewModel = RegistroViewModel(mockk<Application>(relaxed = true), repositorio)
    }

    /** Llena el formulario con datos válidos; cada prueba cambia solo el campo que le interesa. */
    private fun llenar(
        nombre: String = "Ana Perez",
        email: String = "ana@correo.cl",
        password: String = "clave1234",
        confirmar: String = password
    ) {
        viewModel.onNombre(nombre)
        viewModel.onEmail(email)
        viewModel.onPassword(password)
        viewModel.onConfirmar(confirmar)
    }

    @Test
    fun `un correo invalido muestra error y no llama al repositorio`() {
        llenar(email = "correo-invalido")

        viewModel.registrar()

        assertEquals("Correo inválido", viewModel.uiState.value.errores["email"])
        assertFalse(viewModel.uiState.value.registrado)
        coVerify(exactly = 0) { repositorio.registrar(any(), any(), any(), any()) }
    }

    @Test
    fun `datos validos registran la cuenta`() {
        coEvery { repositorio.registrar(any(), any(), any(), any()) } just Runs
        llenar()

        viewModel.registrar()

        assertTrue(viewModel.uiState.value.registrado)
        assertFalse(viewModel.uiState.value.cargando)
        assertNull(viewModel.uiState.value.errorGeneral)
        coVerify(exactly = 1) { repositorio.registrar("Ana Perez", "ana@correo.cl", "", "clave1234") }
    }

    @Test
    fun `si el backend rechaza el registro se muestra su mensaje`() {
        coEvery { repositorio.registrar(any(), any(), any(), any()) } throws ErrorUsuario("El correo ya está registrado")
        llenar()

        viewModel.registrar()

        assertFalse(viewModel.uiState.value.registrado)
        assertFalse(viewModel.uiState.value.cargando)
        assertEquals("El correo ya está registrado", viewModel.uiState.value.errorGeneral)
    }
}
