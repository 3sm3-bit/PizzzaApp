package com.pizzza.pizzzaapp.feature.auth

import com.pizzza.pizzzaapp.core.testing.MainDispatcherRule
import com.pizzza.pizzzaapp.core.ui.singleton.AppDataOrder
import com.pizzza.pizzzaapp.core.ui.singleton.GlobalUiStateManager
import com.pizzza.pizzzaapp.feature.auth.AuthTestData.loginResponse
import com.pizzza.pizzzaapp.feature.auth.AuthTestData.user
import com.pizzza.pizzzaapp.repository.network.exception.UiTayApiException
import com.pizzza.pizzzaapp.repository.network.exception.UnAuthorizedException
import com.pizzza.pizzzaapp.repository.network.model.LoginRequest
import com.pizzza.pizzzaapp.usecases.DataUseCase
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.just
import io.mockk.mockk
import io.mockk.runs
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertIs
import kotlin.test.assertNull
import kotlin.test.assertTrue
import org.junit.Rule
import org.junit.Test

/**
 * AuthViewModel: campos del formulario, login y recuperación de la sesión.
 * DataUseCase se simula con MockK; AppDataOrder y GlobalUiStateManager son reales.
 */
class AuthViewModelLoginTest {

    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    private val dataUseCase = mockk<DataUseCase>()
    private val global = GlobalUiStateManager()
    private val appDataOrder = AppDataOrder()
    private val viewModel = AuthViewModel(dataUseCase, global, appDataOrder)

    private val state get() = viewModel.authUiState.value
    private val order get() = appDataOrder.state.value

    // region Campos del formulario

    @Test
    fun `onUserChange y onPassChange actualizan el estado`() {
        viewModel.onUserChange("ana")
        viewModel.onPassChange("secreto")

        assertEquals("ana", state.user)
        assertEquals("secreto", state.pass)
    }

    @Test
    fun `onRegisterFieldChange cambia solo el campo indicado`() {
        viewModel.onRegisterFieldChange(names = "Ana")
        viewModel.onRegisterFieldChange(email = "ana@correo.com")

        assertEquals("Ana", state.names)
        assertEquals("ana@correo.com", state.email)
        assertEquals("", state.lastName)
    }

    @Test
    fun `onRegisterFieldChange quita los espacios del nombre de usuario`() {
        viewModel.onRegisterFieldChange(nameUser = " ana  perez ")

        assertEquals("anaperez", state.nameUser)
    }

    @Test
    fun `onRegisterFieldChange no quita espacios de los demas campos`() {
        viewModel.onRegisterFieldChange(names = "Ana María")

        assertEquals("Ana María", state.names)
    }

    @Test
    fun `updateAddress guarda direccion y coordenadas`() {
        viewModel.updateAddress("Calle 2", "-11", "-76")

        assertEquals("Calle 2", state.address)
        assertEquals("-11", state.latitude)
        assertEquals("-76", state.longitude)
    }

    // endregion

    // region login

    @Test
    fun `login envia usuario y clave sin espacios`() {
        viewModel.onUserChange("  ana ")
        viewModel.onPassChange(" secreto ")
        coEvery { dataUseCase.login(any()) } returns loginResponse()
        coEvery { dataUseCase.saveUserLocal(any()) } just runs

        viewModel.login { }

        coVerify { dataUseCase.login(LoginRequest(nameUser = "ana", password = "secreto")) }
    }

    @Test
    fun `login de cliente guarda el usuario, copia la direccion y continua`() {
        val response = loginResponse(rol = "CLIENTE")
        coEvery { dataUseCase.login(any()) } returns response
        coEvery { dataUseCase.saveUserLocal(any()) } just runs
        var success = false

        viewModel.login { success = true }

        assertTrue(success)
        assertTrue(state.isLoginSuccessful)
        assertEquals("Ana", state.names)
        assertEquals("ana", state.nameUser)
        assertEquals("Pérez", state.lastName)
        assertEquals("Calle 1", order.deliveryAddress)
        assertEquals("-12", order.latitude)
        assertEquals("-77", order.longitude)
        coVerify { dataUseCase.saveUserLocal(response.toUserModel()) }
    }

    @Test
    fun `login acepta ADMIN y el rol sin importar mayusculas`() {
        coEvery { dataUseCase.saveUserLocal(any()) } just runs

        for (rol in listOf("ADMIN", "admin", "cliente")) {
            coEvery { dataUseCase.login(any()) } returns loginResponse(rol = rol)
            var success = false

            viewModel.login { success = true }

            assertTrue(success, "rol $rol debería poder entrar")
        }
    }

    @Test
    fun `login con otro rol se rechaza como no autorizado y no guarda nada`() {
        coEvery { dataUseCase.login(any()) } returns loginResponse(rol = "REPARTIDOR")
        var success = false

        viewModel.login { success = true }

        assertFalse(success)
        assertFalse(state.isLoginSuccessful)
        val error = assertIs<UiTayApiException>(global.uiState.value.errorType)
        assertEquals(401, error.code)
        assertEquals("Usuario no autorizado", error.title)
        coVerify(exactly = 0) { dataUseCase.saveUserLocal(any()) }
        assertEquals("", order.deliveryAddress)
    }

    @Test
    fun `login sin rol se rechaza`() {
        coEvery { dataUseCase.login(any()) } returns loginResponse(rol = null)
        var success = false

        viewModel.login { success = true }

        assertFalse(success)
        coVerify(exactly = 0) { dataUseCase.saveUserLocal(any()) }
    }

    @Test
    fun `login con credenciales invalidas publica el error y no continua`() {
        coEvery { dataUseCase.login(any()) } throws UnAuthorizedException()
        var success = false

        viewModel.login { success = true }

        assertFalse(success)
        assertTrue(global.uiState.value.error)
        assertIs<UnAuthorizedException>(global.uiState.value.errorType)
    }

    @Test
    fun `login muestra el loader mientras espera`() {
        val serverResponds = kotlinx.coroutines.CompletableDeferred<Unit>()
        coEvery { dataUseCase.login(any()) } coAnswers {
            serverResponds.await()
            loginResponse()
        }
        coEvery { dataUseCase.saveUserLocal(any()) } just runs

        viewModel.login { }
        assertTrue(global.uiState.value.loading)

        serverResponds.complete(Unit)
        assertFalse(global.uiState.value.loading)
    }

    // endregion

    // region checkExistingUser / loadUserLocal

    @Test
    fun `checkExistingUser con sesion llena el estado y devuelve el rol`() {
        coEvery { dataUseCase.checkSessionAndRefreshToken() } returns user(rol = "ADMIN")
        var rol: String? = "sin respuesta"

        viewModel.checkExistingUser { rol = it }

        assertEquals("ADMIN", rol)
        assertEquals("Ana", state.names)
        assertEquals("ana@correo.com", state.email)
        assertEquals("5512345678", state.phone)
        assertEquals("Calle 1", state.address)
        assertEquals("Calle 1", order.deliveryAddress)
        assertEquals("-12", order.latitude)
    }

    @Test
    fun `checkExistingUser sin sesion devuelve null`() {
        coEvery { dataUseCase.checkSessionAndRefreshToken() } returns null
        var rol: String? = "sin respuesta"

        viewModel.checkExistingUser { rol = it }

        assertNull(rol)
        assertEquals("", state.names)
        assertEquals("", order.deliveryAddress)
    }

    @Test
    fun `checkExistingUser no muestra el loader`() {
        val serverResponds = kotlinx.coroutines.CompletableDeferred<Unit>()
        coEvery { dataUseCase.checkSessionAndRefreshToken() } coAnswers {
            serverResponds.await()
            null
        }

        viewModel.checkExistingUser { }

        assertFalse(global.uiState.value.loading)
        serverResponds.complete(Unit)
    }

    @Test
    fun `loadUserLocal con usuario llena el estado`() {
        coEvery { dataUseCase.getUserLocal() } returns user()

        viewModel.loadUserLocal()

        assertEquals("Ana", state.names)
        assertEquals("Pérez", state.lastName)
        assertEquals("Calle 1", state.address)
    }

    @Test
    fun `loadUserLocal sin usuario no cambia nada`() {
        coEvery { dataUseCase.getUserLocal() } returns null

        viewModel.loadUserLocal()

        assertEquals(AuthUiState(), state)
    }

    // endregion
}
