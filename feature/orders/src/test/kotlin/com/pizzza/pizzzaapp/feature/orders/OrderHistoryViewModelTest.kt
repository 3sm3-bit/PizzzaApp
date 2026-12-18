package com.pizzza.pizzzaapp.feature.orders

import com.pizzza.pizzzaapp.core.testing.MainDispatcherRule
import com.pizzza.pizzzaapp.core.ui.singleton.GlobalUiStateManager
import com.pizzza.pizzzaapp.feature.orders.OrdersTestData.parentOrder
import com.pizzza.pizzzaapp.feature.orders.OrdersTestData.user
import com.pizzza.pizzzaapp.usecases.DataUseCase
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.mockk
import kotlinx.coroutines.CompletableDeferred
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue
import org.junit.Rule
import org.junit.Test

/** OrderHistoryViewModel: historial de pedidos del usuario. */
class OrderHistoryViewModelTest {

    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    private val dataUseCase = mockk<DataUseCase>()
    private val global = GlobalUiStateManager()
    private val viewModel = OrderHistoryViewModel(dataUseCase, global)

    @Test
    fun `al crearse el historial esta vacio`() {
        assertTrue(viewModel.orders.value.isEmpty())
    }

    @Test
    fun `getOrderHistory carga los pedidos del usuario en el orden recibido`() {
        val pedidos = listOf(parentOrder("1"), parentOrder("2", state = "CONFIRMADO"))
        coEvery { dataUseCase.getUserLocal() } returns user("u1")
        coEvery { dataUseCase.loadParentOrder("u1") } returns pedidos

        viewModel.getOrderHistory()

        assertEquals(pedidos, viewModel.orders.value)
    }

    @Test
    fun `getOrderHistory sin usuario deja la lista vacia`() {
        coEvery { dataUseCase.getUserLocal() } returns null

        viewModel.getOrderHistory()

        assertTrue(viewModel.orders.value.isEmpty())
        coVerify(exactly = 0) { dataUseCase.loadParentOrder(any()) }
    }

    @Test
    fun `getOrderHistory muestra el loader mientras carga`() {
        val serverResponds = CompletableDeferred<Unit>()
        coEvery { dataUseCase.getUserLocal() } returns user()
        coEvery { dataUseCase.loadParentOrder(any()) } coAnswers {
            serverResponds.await()
            emptyList()
        }

        viewModel.getOrderHistory()
        assertTrue(global.uiState.value.loading)

        serverResponds.complete(Unit)
        assertFalse(global.uiState.value.loading)
    }

    @Test
    fun `getOrderHistory con error lo publica y conserva la lista anterior`() {
        val pedidos = listOf(parentOrder("1"))
        coEvery { dataUseCase.getUserLocal() } returns user()
        coEvery { dataUseCase.loadParentOrder(any()) } returns pedidos
        viewModel.getOrderHistory()

        coEvery { dataUseCase.loadParentOrder(any()) } throws RuntimeException("fallo")
        viewModel.getOrderHistory()

        assertTrue(global.uiState.value.error)
        assertEquals(pedidos, viewModel.orders.value)
    }
}
