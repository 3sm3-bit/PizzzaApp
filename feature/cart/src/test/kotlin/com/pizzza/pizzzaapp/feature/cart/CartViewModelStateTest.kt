package com.pizzza.pizzzaapp.feature.cart

import com.pizzza.pizzzaapp.core.testing.MainDispatcherRule
import com.pizzza.pizzzaapp.core.ui.model.OrderUiState
import com.pizzza.pizzzaapp.core.ui.singleton.AppDataOrder
import com.pizzza.pizzzaapp.core.ui.singleton.GlobalUiStateManager
import com.pizzza.pizzzaapp.feature.cart.CartTestData.deliveryProduct
import com.pizzza.pizzzaapp.feature.cart.CartTestData.item
import com.pizzza.pizzzaapp.feature.cart.CartTestData.user
import com.pizzza.pizzzaapp.usecases.DataUseCase
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.mockk
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.test.assertTrue
import org.junit.Rule
import org.junit.Test

/**
 * CartViewModel: cambios de estado del carrito, dirección y precio de delivery.
 * DataUseCase se simula con MockK; AppDataOrder y GlobalUiStateManager son reales.
 */
class CartViewModelStateTest {

    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    private val dataUseCase = mockk<DataUseCase>()
    private val appDataOrder = AppDataOrder()
    private val viewModel = CartViewModel(
        dataUseCase = dataUseCase,
        globalUiStateManager = GlobalUiStateManager(),
        appDataOrder = appDataOrder,
        newId = { CartTestData.FIXED_ID },
    )

    private val state get() = appDataOrder.state.value

    private fun givenState(block: (OrderUiState) -> OrderUiState) = appDataOrder.update(block)

    // region removeCartItem / setInitialTab / selectBranch / resetState

    @Test
    fun `removeCartItem quita solo el item con ese id`() {
        val a = item(id = "a")
        val b = item(id = "b")
        givenState { it.copy(cart = listOf(a, b)) }

        viewModel.removeCartItem(a)

        assertEquals(listOf(b), state.cart)
    }

    @Test
    fun `removeCartItem con un id que no esta no cambia el carrito`() {
        val a = item(id = "a")
        givenState { it.copy(cart = listOf(a)) }

        viewModel.removeCartItem(item(id = "otro"))

        assertEquals(listOf(a), state.cart)
    }

    @Test
    fun `setInitialTab cambia la pestana inicial`() {
        viewModel.setInitialTab(2)

        assertEquals(2, state.initialTab)
    }

    @Test
    fun `selectBranch cambia la sucursal`() {
        viewModel.selectBranch("7")

        assertEquals("7", state.branchId)
    }

    @Test
    fun `resetState deja el estado inicial`() {
        givenState { it.copy(cart = listOf(item(id = "a")), branchId = "9", initialTab = 3) }

        viewModel.resetState()

        assertEquals(OrderUiState(), state)
    }

    @Test
    fun `cartUiState es el estado de AppDataOrder`() {
        viewModel.selectBranch("5")

        assertEquals("5", viewModel.cartUiState.value.branchId)
    }

    // endregion

    // region setReceptionMode

    @Test
    fun `setReceptionMode RECOJO quita el producto de delivery`() {
        givenState { it.copy(selectedDeliveryProduct = deliveryProduct()) }

        viewModel.setReceptionMode("RECOJO", defaultDeliveryProduct = deliveryProduct("50"))

        assertEquals("RECOJO", state.receptionMode)
        assertNull(state.selectedDeliveryProduct)
    }

    @Test
    fun `setReceptionMode DELIVERY conserva el producto ya elegido`() {
        val elegido = deliveryProduct("30")
        givenState { it.copy(receptionMode = "RECOJO", selectedDeliveryProduct = elegido) }

        viewModel.setReceptionMode("DELIVERY", defaultDeliveryProduct = deliveryProduct("50"))

        assertEquals("DELIVERY", state.receptionMode)
        assertEquals(elegido, state.selectedDeliveryProduct)
    }

    @Test
    fun `setReceptionMode DELIVERY sin producto elegido usa el por defecto`() {
        val porDefecto = deliveryProduct("50")
        givenState { it.copy(receptionMode = "RECOJO", selectedDeliveryProduct = null) }

        viewModel.setReceptionMode("DELIVERY", defaultDeliveryProduct = porDefecto)

        assertEquals(porDefecto, state.selectedDeliveryProduct)
    }

    // endregion

    // region loadUserAddress / updateDeliveryAddress

    @Test
    fun `loadUserAddress copia la direccion del usuario si no hay ninguna`() {
        coEvery { dataUseCase.getUserLocal() } returns user(address = "Calle 1", latitude = "-12", longitude = "-77")

        viewModel.loadUserAddress()

        assertEquals("Calle 1", state.deliveryAddress)
        assertEquals("-12", state.latitude)
        assertEquals("-77", state.longitude)
    }

    @Test
    fun `loadUserAddress reemplaza el texto de seleccionar en el mapa`() {
        givenState { it.copy(deliveryAddress = "Selecciona dirección en el mapa") }
        coEvery { dataUseCase.getUserLocal() } returns user(address = "Calle 1")

        viewModel.loadUserAddress()

        assertEquals("Calle 1", state.deliveryAddress)
    }

    @Test
    fun `loadUserAddress no pisa una direccion ya elegida`() {
        givenState { it.copy(deliveryAddress = "Oficina", latitude = "1", longitude = "2") }
        coEvery { dataUseCase.getUserLocal() } returns user(address = "Calle 1")

        viewModel.loadUserAddress()

        assertEquals("Oficina", state.deliveryAddress)
        assertEquals("1", state.latitude)
        assertEquals("2", state.longitude)
    }

    @Test
    fun `loadUserAddress sin usuario no cambia nada`() {
        coEvery { dataUseCase.getUserLocal() } returns null

        viewModel.loadUserAddress()

        assertEquals("", state.deliveryAddress)
    }

    @Test
    fun `updateDeliveryAddress guarda la direccion y borra el precio calculado`() {
        givenState { it.copy(serverCalculatedDeliveryPrice = 25.0) }

        viewModel.updateDeliveryAddress("Calle 2", "-11", "-76")

        assertEquals("Calle 2", state.deliveryAddress)
        assertEquals("-11", state.latitude)
        assertEquals("-76", state.longitude)
        assertNull(state.serverCalculatedDeliveryPrice)
    }

    // endregion

    // region fetchAndCalculateDeliveryPrice

    @Test
    fun `en RECOJO continua sin consultar el precio`() {
        givenState { it.copy(receptionMode = "RECOJO") }
        var ready = false

        viewModel.fetchAndCalculateDeliveryPrice { ready = true }

        assertTrue(ready)
        coVerify(exactly = 0) { dataUseCase.calculatePriceDelivery(any(), any(), any()) }
    }

    @Test
    fun `en DELIVERY guarda el precio del servidor y continua`() {
        givenState { it.copy(receptionMode = "DELIVERY", branchId = "2", latitude = "-12", longitude = "-77") }
        coEvery { dataUseCase.calculatePriceDelivery("2", "-12", "-77") } returns "30"
        var ready = false

        viewModel.fetchAndCalculateDeliveryPrice { ready = true }

        assertTrue(ready)
        assertEquals(30.0, state.serverCalculatedDeliveryPrice)
    }

    @Test
    fun `si el precio no es un numero no lo guarda pero continua`() {
        givenState { it.copy(receptionMode = "DELIVERY") }
        coEvery { dataUseCase.calculatePriceDelivery(any(), any(), any()) } returns "sin cobertura"
        var ready = false

        viewModel.fetchAndCalculateDeliveryPrice { ready = true }

        assertTrue(ready)
        assertNull(state.serverCalculatedDeliveryPrice)
    }

    @Test
    fun `si el servidor falla igual continua`() {
        givenState { it.copy(receptionMode = "DELIVERY") }
        coEvery { dataUseCase.calculatePriceDelivery(any(), any(), any()) } throws RuntimeException("caído")
        var ready = false

        viewModel.fetchAndCalculateDeliveryPrice { ready = true }

        assertTrue(ready)
        assertNull(state.serverCalculatedDeliveryPrice)
    }

    // endregion
}
