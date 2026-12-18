package com.pizzza.pizzzaapp.feature.cart

import com.pizzza.pizzzaapp.core.testing.MainDispatcherRule
import com.pizzza.pizzzaapp.core.ui.base.BaseUiState
import com.pizzza.pizzzaapp.core.ui.model.OrderUiState
import com.pizzza.pizzzaapp.core.ui.singleton.AppDataOrder
import com.pizzza.pizzzaapp.core.ui.singleton.GlobalUiStateManager
import com.pizzza.pizzzaapp.feature.cart.CartTestData.FIXED_ID
import com.pizzza.pizzzaapp.feature.cart.CartTestData.FIXED_ITEM_UID
import com.pizzza.pizzzaapp.feature.cart.CartTestData.item
import com.pizzza.pizzzaapp.feature.cart.CartTestData.product
import com.pizzza.pizzzaapp.feature.cart.CartTestData.user
import com.pizzza.pizzzaapp.repository.network.model.ConfirmOrderRequest
import com.pizzza.pizzzaapp.repository.network.model.CreateOrderMobileResponse
import com.pizzza.pizzzaapp.repository.network.model.OrderResponse
import com.pizzza.pizzzaapp.repository.network.model.ParentOrderResponse
import com.pizzza.pizzzaapp.usecases.DataUseCase
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.mockk
import io.mockk.slot
import kotlinx.coroutines.CompletableDeferred
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue
import org.junit.Rule
import org.junit.Test

/**
 * CartViewModel: pago (startPayment), confirmación (confirmOrder) y
 * cancelación (cancelPendingOrder), incluidos los guards de doble toque.
 */
class CartViewModelPaymentTest {

    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    private val dataUseCase = mockk<DataUseCase>()
    private val global = GlobalUiStateManager()
    private val appDataOrder = AppDataOrder()
    private val viewModel = CartViewModel(
        dataUseCase = dataUseCase,
        globalUiStateManager = global,
        appDataOrder = appDataOrder,
        newId = { FIXED_ID },
    )

    private val state get() = appDataOrder.state.value
    private val sentOrders = slot<List<OrderResponse>>()

    private fun givenState(block: (OrderUiState) -> OrderUiState) = appDataOrder.update(block)

    /**
     * Carrito de 2 ítems a domicilio con delivery de 25 calculado por el servidor:
     * - a: 2 × (100 + 20 de borde de queso) = 240
     * - b: 1 × 35.5 sin borde = 35.5
     * Total de productos 275.5 + delivery 25 = 300.5
     */
    private fun givenDeliveryCart() = givenState {
        it.copy(
            cart = listOf(
                item(id = "a", product = product(uid = "p1", price = "100", priceChosse = "20"), quantity = 2, cheeseFilledCrust = true, note = "sin cebolla"),
                item(id = "b", product = product(uid = "p2", price = "35.5", priceChosse = "20"), quantity = 1),
            ),
            receptionMode = "DELIVERY",
            serverCalculatedDeliveryPrice = 25.0,
            deliveryAddress = "Calle 1",
            latitude = "-12",
            longitude = "-77",
            branchId = "2",
        )
    }

    private fun givenOrderCreated(generalUid: String = "G1") {
        coEvery { dataUseCase.createOrderMobile(capture(sentOrders)) } returns
            CreateOrderMobileResponse(ok = true, ordenGeneral = ParentOrderResponse(uid = generalUid))
    }

    // region startPayment

    @Test
    fun `startPayment crea el pedido, pide la sesion de pago y entrega la URL`() {
        givenDeliveryCart()
        coEvery { dataUseCase.getUserLocal() } returns user()
        givenOrderCreated("G1")
        coEvery { dataUseCase.createPaymentSession(300.5, "ana@correo.com", "G1") } returns "https://pago/1"
        var url: String? = null

        viewModel.startPayment { url = it }

        assertEquals("https://pago/1", url)
        assertEquals("G1", state.pendingOrderUid)
    }

    @Test
    fun `startPayment arma cada item del pedido a domicilio`() {
        givenDeliveryCart()
        coEvery { dataUseCase.getUserLocal() } returns user()
        givenOrderCreated()
        coEvery { dataUseCase.createPaymentSession(any(), any(), any()) } returns "https://pago/1"

        viewModel.startPayment { }

        val (a, b) = sentOrders.captured
        // El delivery se suma solo al primer ítem.
        assertEquals("265", a.priceTotal)
        assertEquals("35.50", b.priceTotal)
        assertEquals("SI", a.cheeseFilledCrust)
        assertEquals("NO", b.cheeseFilledCrust)
        assertEquals("2", a.quantity)
        assertEquals("sin cebolla", a.note)
        assertEquals("25", a.priceDelivery)
        assertEquals("Calle 1", a.address)
        assertEquals("-12", a.latitude)
        assertEquals("-77", a.longitude)
        assertEquals("DELIVERY", a.reception)
        assertEquals("2", a.branchId)
        assertEquals("PENDIENTE", a.state)
        assertEquals("PENDIENTE", a.statePay)
        assertEquals(FIXED_ITEM_UID, a.uid)
        assertEquals("Ana", a.nameClient)
        assertEquals("5512345678", a.phone)
        assertEquals("u1", a.userId)
        assertEquals("poster-p1", a.idProductPoster)
        assertEquals("A1P9X2", a.canal)
    }

    @Test
    fun `startPayment para recoger en local no cobra delivery ni manda ubicacion`() {
        givenDeliveryCart()
        givenState { it.copy(receptionMode = "RECOJO") }
        coEvery { dataUseCase.getUserLocal() } returns user()
        givenOrderCreated()
        coEvery { dataUseCase.createPaymentSession(275.5, any(), any()) } returns "https://pago/1"

        viewModel.startPayment { }

        val (a, _) = sentOrders.captured
        assertEquals("240", a.priceTotal)
        assertEquals("0", a.priceDelivery)
        assertEquals("RECOJO EN LOCAL", a.address)
        assertEquals("0", a.latitude)
        assertEquals("0", a.longitude)
        coVerify { dataUseCase.createPaymentSession(275.5, any(), any()) }
    }

    @Test
    fun `startPayment sin uid del servidor usa un id generado`() {
        givenDeliveryCart()
        coEvery { dataUseCase.getUserLocal() } returns user()
        givenOrderCreated(generalUid = "")
        coEvery { dataUseCase.createPaymentSession(any(), any(), FIXED_ID) } returns "https://pago/1"

        viewModel.startPayment { }

        assertEquals("", state.pendingOrderUid)
        coVerify { dataUseCase.createPaymentSession(any(), any(), FIXED_ID) }
    }

    @Test
    fun `startPayment sin URL no avisa`() {
        givenDeliveryCart()
        coEvery { dataUseCase.getUserLocal() } returns user()
        givenOrderCreated()
        coEvery { dataUseCase.createPaymentSession(any(), any(), any()) } returns ""
        var called = false

        viewModel.startPayment { called = true }

        assertFalse(called)
    }

    @Test
    fun `startPayment con carrito vacio no llama al servidor y libera el guard`() {
        var called = false

        viewModel.startPayment { called = true }

        assertFalse(called)
        assertFalse(appDataOrder.isStartingPayment.get())
        coVerify(exactly = 0) { dataUseCase.createOrderMobile(any()) }
    }

    @Test
    fun `startPayment con doble toque crea un solo pedido`() {
        givenDeliveryCart()
        coEvery { dataUseCase.getUserLocal() } returns user()
        val serverResponds = CompletableDeferred<Unit>()
        coEvery { dataUseCase.createOrderMobile(any()) } coAnswers {
            serverResponds.await()
            CreateOrderMobileResponse(ok = true, ordenGeneral = ParentOrderResponse(uid = "G1"))
        }
        coEvery { dataUseCase.createPaymentSession(any(), any(), any()) } returns "https://pago/1"
        var urls = 0

        viewModel.startPayment { urls++ }
        viewModel.startPayment { urls++ }
        serverResponds.complete(Unit)

        assertEquals(1, urls)
        coVerify(exactly = 1) { dataUseCase.createOrderMobile(any()) }
    }

    @Test
    fun `startPayment con error lo muestra y permite reintentar`() {
        givenDeliveryCart()
        coEvery { dataUseCase.getUserLocal() } returns user()
        coEvery { dataUseCase.createOrderMobile(any()) } throws RuntimeException("caído")

        viewModel.startPayment { }

        assertTrue(global.uiState.value.error)
        assertFalse(appDataOrder.isStartingPayment.get())

        viewModel.startPayment { }
        coVerify(exactly = 2) { dataUseCase.createOrderMobile(any()) }
    }

    // endregion

    // region confirmOrder

    @Test
    fun `confirmOrder con pedido pendiente solo lo confirma`() {
        givenDeliveryCart()
        givenState { it.copy(pendingOrderUid = "G1") }
        coEvery { dataUseCase.confirmOrderMobile(any(), any()) } returns CreateOrderMobileResponse(ok = true)
        var completed = false

        viewModel.confirmOrder(statePay = "PAGADO") { completed = true }

        assertTrue(completed)
        coVerify { dataUseCase.confirmOrderMobile("G1", ConfirmOrderRequest(state = "CONFIRMADO", statePay = "PAGADO")) }
        coVerify(exactly = 0) { dataUseCase.createOrderMobile(any()) }
    }

    @Test
    fun `confirmOrder limpia el carrito y abre la pestana de pedidos`() {
        givenDeliveryCart()
        givenState { it.copy(pendingOrderUid = "G1", ordersLoaded = true) }
        coEvery { dataUseCase.confirmOrderMobile(any(), any()) } returns CreateOrderMobileResponse(ok = true)

        viewModel.confirmOrder { }

        assertTrue(state.cart.isEmpty())
        assertEquals("", state.pendingOrderUid)
        assertEquals(3, state.initialTab)
        assertFalse(state.ordersLoaded)
    }

    @Test
    fun `confirmOrder sin pendiente crea el pedido confirmado y lo confirma`() {
        givenDeliveryCart()
        coEvery { dataUseCase.getUserLocal() } returns user()
        givenOrderCreated("G2")
        coEvery { dataUseCase.confirmOrderMobile(any(), any()) } returns CreateOrderMobileResponse(ok = true)

        viewModel.confirmOrder(statePay = "PAGADO") { }

        val (a, _) = sentOrders.captured
        assertEquals("CONFIRMADO", a.state)
        assertEquals("PAGADO", a.statePay)
        assertEquals("265", a.priceTotal)
        coVerify { dataUseCase.confirmOrderMobile("G2", ConfirmOrderRequest(state = "CONFIRMADO", statePay = "PAGADO")) }
    }

    @Test
    fun `confirmOrder sin uid del servidor no confirma pero termina`() {
        givenDeliveryCart()
        coEvery { dataUseCase.getUserLocal() } returns user()
        givenOrderCreated(generalUid = "")
        var completed = false

        viewModel.confirmOrder { completed = true }

        assertTrue(completed)
        coVerify(exactly = 0) { dataUseCase.confirmOrderMobile(any(), any()) }
    }

    @Test
    fun `confirmOrder sin carrito ni pendiente no llama al servidor`() {
        var completed = false

        viewModel.confirmOrder { completed = true }

        assertTrue(completed)
        coVerify(exactly = 0) { dataUseCase.createOrderMobile(any()) }
        coVerify(exactly = 0) { dataUseCase.confirmOrderMobile(any(), any()) }
    }

    @Test
    fun `confirmOrder con doble llamada confirma una sola vez`() {
        givenState { it.copy(pendingOrderUid = "G1") }
        val serverResponds = CompletableDeferred<Unit>()
        coEvery { dataUseCase.confirmOrderMobile(any(), any()) } coAnswers {
            serverResponds.await()
            CreateOrderMobileResponse(ok = true)
        }
        var completed = 0

        viewModel.confirmOrder { completed++ }
        viewModel.confirmOrder { completed++ }
        serverResponds.complete(Unit)

        assertEquals(1, completed)
        coVerify(exactly = 1) { dataUseCase.confirmOrderMobile(any(), any()) }
    }

    @Test
    fun `el guard de confirmacion se comparte entre instancias del ViewModel`() {
        givenState { it.copy(pendingOrderUid = "G1") }
        val serverResponds = CompletableDeferred<Unit>()
        coEvery { dataUseCase.confirmOrderMobile(any(), any()) } coAnswers {
            serverResponds.await()
            CreateOrderMobileResponse(ok = true)
        }
        // Como MainActivity (deep link) y PaymentWebView: dos ViewModels, mismo AppDataOrder.
        val other = CartViewModel(dataUseCase, global, appDataOrder, newId = { FIXED_ID })

        viewModel.confirmOrder { }
        other.confirmOrder { }
        serverResponds.complete(Unit)

        coVerify(exactly = 1) { dataUseCase.confirmOrderMobile(any(), any()) }
    }

    @Test
    fun `confirmOrder con error no termina, conserva el carrito y permite reintentar`() {
        givenDeliveryCart()
        givenState { it.copy(pendingOrderUid = "G1") }
        coEvery { dataUseCase.confirmOrderMobile(any(), any()) } throws RuntimeException("caído")
        var completed = false

        viewModel.confirmOrder { completed = true }

        assertFalse(completed)
        assertEquals(2, state.cart.size)
        assertEquals("G1", state.pendingOrderUid)
        assertTrue(global.uiState.value.error)
        assertFalse(appDataOrder.isConfirmingOrder.get())
    }

    // endregion

    // region cancelPendingOrder

    @Test
    fun `cancelPendingOrder limpia, termina y borra el pedido en el servidor`() {
        givenDeliveryCart()
        givenState { it.copy(pendingOrderUid = "G1") }
        coEvery { dataUseCase.deleteGeneralOrder("G1") } returns "ok"
        var completed = false

        viewModel.cancelPendingOrder { completed = true }

        assertTrue(completed)
        assertTrue(state.cart.isEmpty())
        assertEquals("", state.pendingOrderUid)
        coVerify { dataUseCase.deleteGeneralOrder("G1") }
    }

    @Test
    fun `cancelPendingOrder termina antes de esperar al servidor`() {
        givenState { it.copy(pendingOrderUid = "G1") }
        val serverResponds = CompletableDeferred<String>()
        coEvery { dataUseCase.deleteGeneralOrder(any()) } coAnswers { serverResponds.await() }
        var completed = false

        viewModel.cancelPendingOrder { completed = true }

        assertTrue(completed)
        // Mientras borra en segundo plano no muestra el loader.
        assertFalse(global.uiState.value.loading)
        serverResponds.complete("ok")
    }

    @Test
    fun `cancelPendingOrder sin pendiente no llama al servidor`() {
        givenDeliveryCart()
        var completed = false

        viewModel.cancelPendingOrder { completed = true }

        assertTrue(completed)
        assertTrue(state.cart.isEmpty())
        coVerify(exactly = 0) { dataUseCase.deleteGeneralOrder(any()) }
    }

    @Test
    fun `cancelPendingOrder no muestra error si el borrado falla`() {
        givenState { it.copy(pendingOrderUid = "G1") }
        coEvery { dataUseCase.deleteGeneralOrder(any()) } throws RuntimeException("caído")

        viewModel.cancelPendingOrder()

        assertEquals(BaseUiState(), global.uiState.value)
        assertNull(global.uiState.value.errorType)
    }

    // endregion
}
