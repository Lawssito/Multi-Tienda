package com.bexai.multitienda

import com.bexai.multitienda.model.Usuario
import com.bexai.multitienda.viewmodel.comun.LoginViewModel
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith

import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertNull

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class LoginViewModelTest {

    private lateinit var viewModel: LoginViewModel

    @Before
    fun setUp() {
        viewModel = LoginViewModel()
    }

    @Test
    fun `correo_vacio_login`() {
        viewModel.onEmailChange("")

        viewModel.onLoginClick()

        assertEquals("Ingrese correo", viewModel.uiState.value.emailError)
    }

    @Test
    fun `correo_invalido_login`() {
        viewModel.onEmailChange("correo-invalido")

        viewModel.onLoginClick()

        assertEquals("Correo invalido", viewModel.uiState.value.emailError)
    }

    @Test
    fun `credenciales_incorrectas_login`() {
        viewModel.onEmailChange("usuario@test.com")
        viewModel.onPasswordChange("password123")
        viewModel.onLoginClick()

        assertEquals("Correo o contraseña incorrectos", viewModel.uiState.value.errorGeneral)
    }

    @Test
    fun `login_correcto_operador`() {
        viewModel.onEmailChange("operador@stockmulti.com")
        viewModel.onPasswordChange("opedemo123")
        viewModel.onLoginClick()

        assertNull(viewModel.uiState.value.errorGeneral)
        assertNotNull(viewModel.uiState.value.usuarioAutenticado)
        assertEquals("Operador Demo", viewModel.uiState.value.usuarioAutenticado?.nombre)
    }

    @Test
    fun `login_correcto_encargado`() {
        viewModel.onEmailChange("encargado@stockmulti.com")
        viewModel.onPasswordChange("opedemo123")
        viewModel.onLoginClick()

        assertNull(viewModel.uiState.value.errorGeneral)
        assertNotNull(viewModel.uiState.value.usuarioAutenticado)
        assertEquals("Encargado Demo", viewModel.uiState.value.usuarioAutenticado?.nombre)
    }

    @Test
    fun `login_correcto_gerencia`() {
        viewModel.onEmailChange("gerencia@stockmulti.com")
        viewModel.onPasswordChange("opedemo123")
        viewModel.onLoginClick()

        assertNull(viewModel.uiState.value.errorGeneral)
        assertNotNull(viewModel.uiState.value.usuarioAutenticado)
        assertEquals("Gerencia Demo", viewModel.uiState.value.usuarioAutenticado?.nombre)
    }

    @Test
    fun `contrasena_vacia_login`() {
        viewModel.onEmailChange("test@test.com")
        viewModel.onPasswordChange("")
        viewModel.onLoginClick()

        assertEquals("Ingrese contraseña", viewModel.uiState.value.passwordError)
    }

    @Test
    fun `contrasena_corta_login`() {
        viewModel.onEmailChange("test@test.com")
        viewModel.onPasswordChange("short")
        viewModel.onLoginClick()

        assertEquals("Contraseña debe tener al menos 8 caracteres", viewModel.uiState.value.passwordError)
    }

    @Test
    fun `contrasena_8mas_login`() {
        viewModel.onEmailChange("test@test.com")
        viewModel.onPasswordChange("abcdefgh")
        viewModel.onLoginClick()

        assertNull(viewModel.uiState.value.passwordError)
    }

    @Test
    fun `escribir_correo_limpia_error_general`() {
        viewModel.onPasswordChange("password123")
        viewModel.onEmailChange("nuevo@test.com")
        viewModel.onLoginClick()

        assertEquals("Correo o contraseña incorrectos", viewModel.uiState.value.errorGeneral)
    }

    @Test
    fun `escribir_contraseña_limpia_error_general`() {
        viewModel.onEmailChange("usuario@test.com")
        viewModel.onPasswordChange("nuevaClave")
        viewModel.onLoginClick()

        assertEquals("Correo o contraseña incorrectos", viewModel.uiState.value.errorGeneral)
    }
}