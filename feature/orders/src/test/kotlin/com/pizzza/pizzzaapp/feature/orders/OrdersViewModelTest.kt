package com.pizzza.pizzzaapp.feature.orders

import com.pizzza.pizzzaapp.core.testing.MainDispatcherRule
import com.pizzza.pizzzaapp.core.ui.base.BaseUiState
import com.pizzza.pizzzaapp.core.ui.model.OrderUiState
import com.pizzza.pizzzaapp.core.ui.singleton.AppDataOrder
import com.pizzza.pizzzaapp.core.ui.singleton.GlobalUiStateManager
import com.pizzza.pizzzaapp.feature.orders.OrdersTestData.branch
import com.pizzza.pizzzaapp.feature.orders.OrdersTestData.homeData
import com.pizzza.pizzzaapp.feature.orders.OrdersTestData.parentOrder
import com.pizzza.pizzzaapp.feature.orders.OrdersTestData.product
import com.pizzza.pizzzaapp.feature.orders.OrdersTestData.user
import com.pizzza.pizzzaapp.usecases.DataUseCase
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.mockk
import kotlinx.coroutines.CompletableDeferred
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue
import org.junit.Rule
import org.junit.Test

/**
 * OrdersViewModel: menú local, lista y detalle de pedidos, selección y carrito.
 * DataUseCase se simula con MockK; AppDataOrder y GlobalUiStateManager son reales.
 */
class OrdersViewModelTest {

    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    private val dataUseCase = mockk<DataUseCase>()
    private val global = GlobalUiStateManager()
    private val appDataOrder = AppDataOrder()
    private val viewModel = OrdersViewModel(dataUseCase, global, appDataOrder)

    private val state get() = appDataOrder.state.value

    // region loadProductsFromLocal

    @Test
    fun `loadProductsFromLocal reparte el menu y elige la sucursal`() {
        val data = homeData(branches = listOf(branch("3"), branch("4")))
        coEvery { dataUseCase.loadHomeDataFromLocal() } returns data

        viewModel.loadProductsFromLocal()

        assertEquals(data.products, state.products)
        assertEquals(data.pizzaProducts, state.pizzaProducts)
        assertEquals(data.deliveryProducts, state.deliveryProducts)
        assertEquals(data.branches, state.branches)
        assertEquals("3", state.branchId)
    }

    @Test
    fun `loadProductsFromLocal sin sucursales conserva las anteriores`() {
        val anteriores = listOf(branch("9"))
        appDataOrder.update { it.copy(branches = anteriores, branchId = "9") }
        coEvery { dataUseCase.loadHomeDataFromLocal() } returns homeData(branches = emptyList())

        viewModel.loadProductsFromLocal()

        assertEquals(anteriores, state.branches)
        assertEquals("9", state.branchId)
    }

    @Test
    fun `loadProductsFromLocal con error no cambia nada ni muestra error`() {
        coEvery { dataUseCase.loadHomeDataFromLocal() } throws RuntimeException("fallo")

        viewModel.loadProductsFromLocal()

        assertEquals(OrderUiState(), state)
        assertEquals(BaseUiState(), global.uiState.value)
    }

    // endregion

    // region getGeneralOrderList

    @Test
    fun `getGeneralOrderList ordena confirmados, luego listos, luego el resto`() {
        coEvery { dataUseCase.getUserLocal() } returns user("u1")
        coEvery { dataUseCase.loadParentOrder("u1") } returns listOf(
            parentOrder("1", state = "PENDIENTE"),
            parentOrder("2", state = "LISTO"),
            parentOrder("3", state = "ENTREGADO"),
            parentOrder("4", state = "CONFIRMADO"),
        )

        viewModel.getGeneralOrderList()

        assertEquals(listOf("4", "2", "1", "3"), state.orders.map { it.uid })
        assertTrue(state.ordersLoaded)
    }

    @Test
    fun `el orden ignora mayusculas y espacios del estado`() {
        coEvery { dataUseCase.getUserLocal() } returns user()
        coEvery { dataUseCase.loadParentOrder(any()) } returns listOf(
            parentOrder("1", state = "otro"),
            parentOrder("2", state = " listo "),
            parentOrder("3", state = "confirmado"),
        )

        viewModel.getGeneralOrderList()

        assertEquals(listOf("3", "2", "1"), state.orders.map { it.uid })
    }

    @Test
    fun `getGeneralOrderList ya cargado no vuelve a pedir`() {
        appDataOrder.update { it.copy(ordersLoaded = true) }

        viewModel.getGeneralOrderList()

        coVerify(exactly = 0) { dataUseCase.loadParentOrder(any()) }
    }

    @Test
    fun `getGeneralOrderList forzado pide aunque ya este cargado`() {
        appDataOrder.update { it.copy(ordersLoaded = true) }
        coEvery { dataUseCase.getUserLocal() } returns user()
        coEvery { dataUseCase.loadParentOrder(any()) } returns listOf(parentOrder("1"))

        viewModel.getGeneralOrderList(forceLoading = true)

        assertEquals(listOf("1"), state.orders.map { it.uid })
    }

    @Test
    fun `getGeneralOrderList sin usuario deja la lista vacia y cargada`() {
        appDataOrder.update { it.copy(orders = listOf(parentOrder("viejo"))) }
        coEvery { dataUseCase.getUserLocal() } returns null

        viewModel.getGeneralOrderList()

        assertTrue(state.orders.isEmpty())
        assertTrue(state.ordersLoaded)
        coVerify(exactly = 0) { dataUseCase.loadParentOrder(any()) }
    }

    @Test
    fun `getGeneralOrderList normal no muestra loader y forzado si`() {
        val serverResponds = CompletableDeferred<Unit>()
        coEvery { dataUseCase.getUserLocal() } returns user()
        coEvery { dataUseCase.loadParentOrder(any()) } coAnswers {
            serverResponds.await()
            emptyList()
        }

        viewModel.getGeneralOrderList()
        assertFalse(global.uiState.value.loading)
        serverResponds.complete(Unit)

        val again = CompletableDeferred<Unit>()
        coEvery { dataUseCase.loadParentOrder(any()) } coAnswers {
            again.await()
            emptyList()
        }
        viewModel.getGeneralOrderList(forceLoading = true)
        assertTrue(global.uiState.value.loading)
        again.complete(Unit)
    }

    @Test
    fun `getGeneralOrderList con error lo publica y no marca como cargado`() {
        coEvery { dataUseCase.getUserLocal() } returns user()
        coEvery { dataUseCase.loadParentOrder(any()) } throws RuntimeException("fallo")

        viewModel.getGeneralOrderList()

        assertTrue(global.uiState.value.error)
        assertFalse(state.ordersLoaded)
    }

    // endregion

    // region getOrderDetail / selectOrder / selectProduct

    @Test
    fun `getOrderDetail guarda el pedido actualizado`() {
        val actualizado = parentOrder("G1", state = "LISTO")
        coEvery { dataUseCase.getOrderById("G1") } returns actualizado

        viewModel.getOrderDetail("G1")

        assertEquals(actualizado, state.selectedOrder)
    }

    @Test
    fun `getOrderDetail con error conserva el pedido seleccionado`() {
        val actual = parentOrder("G1")
        appDataOrder.update { it.copy(selectedOrder = actual) }
        coEvery { dataUseCase.getOrderById(any()) } throws RuntimeException("fallo")

        viewModel.getOrderDetail("G1")

        assertEquals(actual, state.selectedOrder)
        assertTrue(global.uiState.value.error)
    }

    @Test
    fun `selectOrder y selectProduct asignan y aceptan null`() {
        val pedido = parentOrder("G1")
        val pizza = product()

        viewModel.selectOrder(pedido)
        viewModel.selectProduct(pizza)
        assertEquals(pedido, state.selectedOrder)
        assertEquals(pizza, state.selectedProduct)

        viewModel.selectOrder(null)
        viewModel.selectProduct(null)
        assertNull(state.selectedOrder)
        assertNull(state.selectedProduct)
    }

    // endregion

    // region addToCart / resetOrderState

    @Test
    fun `addToCart agrega un item nuevo`() {
        val pizza = product("p1")

        viewModel.addToCart(pizza, quantity = 2, typeDough = "DELGADA", cheeseFilledCrust = true, note = "bien cocida")

        val item = state.cart.single()
        assertEquals(pizza, item.product)
        assertEquals(2, item.quantity)
        assertEquals("DELGADA", item.typeDough)
        assertTrue(item.cheeseFilledCrust)
        assertEquals("bien cocida", item.note)
    }

    @Test
    fun `addToCart del mismo producto con las mismas opciones suma la cantidad`() {
        val pizza = product("p1")

        viewModel.addToCart(pizza, 1, "TRADICIONAL", false, "")
        viewModel.addToCart(pizza, 2, "TRADICIONAL", false, "")

        assertEquals(1, state.cart.size)
        assertEquals(3, state.cart.single().quantity)
    }

    @Test
    fun `addToCart con otra masa, borde o nota crea otro item`() {
        val pizza = product("p1")

        viewModel.addToCart(pizza, 1, "TRADICIONAL", false, "")
        viewModel.addToCart(pizza, 1, "DELGADA", false, "")
        viewModel.addToCart(pizza, 1, "TRADICIONAL", true, "")
        viewModel.addToCart(pizza, 1, "TRADICIONAL", false, "sin cebolla")

        assertEquals(4, state.cart.size)
        assertTrue(state.cart.all { it.quantity == 1 })
    }

    @Test
    fun `addToCart de otro producto crea otro item`() {
        viewModel.addToCart(product("p1"), 1, "TRADICIONAL", false, "")
        viewModel.addToCart(product("p2"), 1, "TRADICIONAL", false, "")

        assertEquals(listOf("p1", "p2"), state.cart.map { it.product.uid })
    }

    @Test
    fun `resetOrderState deja el estado inicial`() {
        viewModel.addToCart(product(), 1, "TRADICIONAL", false, "")
        appDataOrder.update { it.copy(ordersLoaded = true, branchId = "7") }

        viewModel.resetOrderState()

        assertEquals(OrderUiState(), state)
    }

    // endregion
}
