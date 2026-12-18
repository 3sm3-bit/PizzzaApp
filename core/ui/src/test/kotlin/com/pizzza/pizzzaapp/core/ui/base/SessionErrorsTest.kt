package com.pizzza.pizzzaapp.core.ui.base

import com.pizzza.pizzzaapp.core.ui.R
import com.pizzza.pizzzaapp.core.ui.model.OrderItem
import com.pizzza.pizzzaapp.core.ui.model.OrderUiState
import com.pizzza.pizzzaapp.core.ui.singleton.AppDataOrder
import com.pizzza.pizzzaapp.model.ProductModel
import com.pizzza.pizzzaapp.repository.network.exception.ErrorNetwork
import com.pizzza.pizzzaapp.repository.network.exception.UiTayApiException
import com.pizzza.pizzzaapp.repository.network.exception.UnAuthorizedException
import com.pizzza.pizzzaapp.usecases.DataUseCase
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.just
import io.mockk.mockk
import io.mockk.runs
import kotlinx.coroutines.test.runTest
import kotlin.test.assertEquals
import org.junit.Test

/** Textos del diálogo de error (mapperError) y limpieza de sesión expirada (SessionCleaner). */
class SessionErrorsTest {

    // region mapperError

    private val sessionExpired = Triple(
        R.drawable.ic_pizzza,
        "Sesión Expirada",
        "Tu sesión ha caducado. Por favor, vuelve a iniciar sesión.",
    )

    @Test
    fun `sesion expirada muestra el mensaje de sesion caducada`() {
        assertEquals(sessionExpired, UnAuthorizedException().mapperError())
    }

    @Test
    fun `un 401 de la API tambien es sesion expirada aunque traiga su propio titulo`() {
        val error = UiTayApiException(code = 401, title = "Usuario no autorizado", messageApi = "No puede entrar")

        assertEquals(sessionExpired, error.mapperError())
    }

    @Test
    fun `un error de la API usa su titulo y mensaje`() {
        val error = UiTayApiException(code = 500, title = "Sin stock", messageApi = "No hay pizzas")

        assertEquals(Triple(R.drawable.ic_pizzza, "Sin stock", "No hay pizzas"), error.mapperError())
    }

    @Test
    fun `un error de la API sin titulo ni mensaje usa los textos por defecto`() {
        val error = UiTayApiException(code = 500, title = "", messageApi = "")

        assertEquals(
            Triple(R.drawable.ic_pizzza, "Error", "Ocurrió un error inesperado"),
            error.mapperError(),
        )
    }

    @Test
    fun `otro error usa su mensaje con titulo Error`() {
        assertEquals(
            Triple(R.drawable.ic_pizzza, "Error", "No hay conexión a internet"),
            ErrorNetwork().mapperError(),
        )
    }

    @Test
    fun `otro error sin mensaje usa el texto por defecto`() {
        assertEquals(
            Triple(R.drawable.ic_pizzza, "Error", "Ocurrió un error inesperado"),
            Throwable().mapperError(),
        )
    }

    // endregion

    // region SessionCleaner

    private val dataUseCase = mockk<DataUseCase>()
    private val appDataOrder = AppDataOrder().apply {
        update { it.copy(cart = listOf(OrderItem(product = ProductModel(uid = "p1"))), deliveryAddress = "Calle 1") }
    }
    private val cleaner = SessionCleaner(dataUseCase, appDataOrder)

    @Test
    fun `clear cierra la sesion local y reinicia el pedido`() = runTest {
        coEvery { dataUseCase.logout() } just runs

        cleaner.clear()

        coVerify { dataUseCase.logout() }
        assertEquals(OrderUiState(), appDataOrder.state.value)
    }

    @Test
    fun `clear reinicia el pedido aunque el logout falle`() = runTest {
        coEvery { dataUseCase.logout() } throws RuntimeException("fallo")

        cleaner.clear()

        assertEquals(OrderUiState(), appDataOrder.state.value)
    }

    // endregion
}
