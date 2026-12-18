package com.pizzza.pizzzaapp.feature.auth

import com.pizzza.pizzzaapp.core.testing.MainDispatcherRule
import com.pizzza.pizzzaapp.core.ui.model.OrderItem
import com.pizzza.pizzzaapp.core.ui.model.OrderUiState
import com.pizzza.pizzzaapp.core.ui.singleton.AppDataOrder
import com.pizzza.pizzzaapp.core.ui.singleton.GlobalUiStateManager
import com.pizzza.pizzzaapp.feature.auth.AuthTestData.parentOrder
import com.pizzza.pizzzaapp.feature.auth.AuthTestData.user
import com.pizzza.pizzzaapp.model.ProductModel
import com.pizzza.pizzzaapp.repository.network.model.UserResponse
import com.pizzza.pizzzaapp.usecases.DataUseCase
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.just
import io.mockk.mockk
import io.mockk.runs
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue
import org.junit.Rule
import org.junit.Test

/**
 * AuthViewModel: registro, cierre de sesión y eliminación de cuenta.
 * DataUseCase se simula con MockK; AppDataOrder y GlobalUiStateManager son reales.
 */
class AuthViewModelAccountTest {

    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    private val dataUseCase = mockk<DataUseCase>()
    private val global = GlobalUiStateManager()
    private val appDataOrder = AppDataOrder()
    private val viewModel = AuthViewModel(dataUseCase, global, appDataOrder)

    private val order get() = appDataOrder.state.value

    private val pizza = ProductModel(uid = "p1", nameProduct = "Pizza", price = "100")

    /** Sesión con carrito, dirección, pedidos y selecciones; además productos del menú. */
    private fun givenSessionData() = appDataOrder.update {
        it.copy(
            products = listOf(pizza),
            cart = listOf(OrderItem(id = "a", product = pizza)),
            deliveryAddress = "Calle 1",
            latitude = "-12",
            longitude = "-77",
            selectedProduct = pizza,
            selectedOrder = parentOrder(),
            orders = listOf(parentOrder()),
            ordersLoaded = true,
        )
    }

    private fun assertSessionDataCleared() {
        assertTrue(order.cart.isEmpty())
        assertEquals("", order.deliveryAddress)
        assertEquals("", order.latitude)
        assertEquals("", order.longitude)
        assertNull(order.selectedOrder)
        assertNull(order.selectedProduct)
        assertTrue(order.orders.isEmpty())
        assertFalse(order.ordersLoaded)
    }

    // region register

    @Test
    fun `register envia los datos sin espacios y el celular con prefijo +52`() {
        viewModel.onRegisterFieldChange(
            nameUser = "ana",
            names = " Ana ",
            lastName = " Pérez ",
            email = " ana@correo.com ",
            pass = " secreto ",
            phone = " 5512345678 ",
            address = " Calle 1 ",
            latitude = "-12",
            longitude = "-77",
        )
        coEvery { dataUseCase.registerUser(any()) } returns "creado"

        viewModel.register { }

        coVerify {
            dataUseCase.registerUser(
                UserResponse(
                    nameUser = "ana",
                    names = "Ana",
                    lastName = "Pérez",
                    document = "11111111",
                    email = "ana@correo.com",
                    password = "secreto",
                    phone = "+525512345678",
                    address = "Calle 1",
                    rol = "CLIENTE",
                    area = "1",
                    longitude = "-77",
                    latitude = "-12",
                )
            )
        }
    }

    @Test
    fun `register entrega la respuesta del servidor`() {
        coEvery { dataUseCase.registerUser(any()) } returns "creado"
        var result: String? = null

        viewModel.register { result = it }

        assertEquals("creado", result)
    }

    @Test
    fun `register con error lo publica y no continua`() {
        coEvery { dataUseCase.registerUser(any()) } throws RuntimeException("usuario ya existe")
        var called = false

        viewModel.register { called = true }

        assertFalse(called)
        assertTrue(global.uiState.value.error)
    }

    // endregion

    // region logout

    @Test
    fun `logout cierra la sesion local y limpia los datos del usuario`() {
        givenSessionData()
        coEvery { dataUseCase.logout() } just runs
        var success = false

        viewModel.logout { success = true }

        assertTrue(success)
        coVerify { dataUseCase.logout() }
        assertSessionDataCleared()
    }

    @Test
    fun `logout conserva el menu`() {
        givenSessionData()
        coEvery { dataUseCase.logout() } just runs

        viewModel.logout { }

        assertEquals(listOf(pizza), order.products)
    }

    @Test
    fun `logout con error no limpia ni continua`() {
        givenSessionData()
        coEvery { dataUseCase.logout() } throws RuntimeException("fallo")
        var success = false

        viewModel.logout { success = true }

        assertFalse(success)
        assertEquals(1, order.cart.size)
        assertTrue(global.uiState.value.error)
    }

    // endregion

    // region deleteUser

    @Test
    fun `deleteUser con usuario elimina la cuenta en el servidor y limpia`() {
        givenSessionData()
        coEvery { dataUseCase.getUserLocal() } returns user(uid = "u1")
        coEvery { dataUseCase.deleteUser("u1") } returns "eliminado"
        var success = false

        viewModel.deleteUser { success = true }

        assertTrue(success)
        coVerify { dataUseCase.deleteUser("u1") }
        coVerify(exactly = 0) { dataUseCase.logout() }
        assertSessionDataCleared()
    }

    @Test
    fun `deleteUser sin usuario solo cierra la sesion local`() {
        givenSessionData()
        coEvery { dataUseCase.getUserLocal() } returns null
        coEvery { dataUseCase.logout() } just runs
        var success = false

        viewModel.deleteUser { success = true }

        assertTrue(success)
        coVerify { dataUseCase.logout() }
        coVerify(exactly = 0) { dataUseCase.deleteUser(any()) }
        assertSessionDataCleared()
    }

    @Test
    fun `deleteUser con uid vacio solo cierra la sesion local`() {
        coEvery { dataUseCase.getUserLocal() } returns user(uid = "")
        coEvery { dataUseCase.logout() } just runs

        viewModel.deleteUser { }

        coVerify { dataUseCase.logout() }
        coVerify(exactly = 0) { dataUseCase.deleteUser(any()) }
    }

    @Test
    fun `deleteUser con error del servidor no limpia ni continua`() {
        givenSessionData()
        coEvery { dataUseCase.getUserLocal() } returns user(uid = "u1")
        coEvery { dataUseCase.deleteUser(any()) } throws RuntimeException("fallo")
        var success = false

        viewModel.deleteUser { success = true }

        assertFalse(success)
        assertEquals(1, order.cart.size)
        assertEquals("Calle 1", order.deliveryAddress)
        assertTrue(global.uiState.value.error)
    }

    // endregion

    @Test
    fun `el estado inicial del ViewModel es el formulario vacio`() {
        assertEquals(AuthUiState(), viewModel.authUiState.value)
        assertEquals(OrderUiState(), order)
    }
}
