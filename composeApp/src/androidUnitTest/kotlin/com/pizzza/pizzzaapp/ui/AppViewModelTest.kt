package com.pizzza.pizzzaapp.ui

import com.pizzza.pizzzaapp.core.testing.MainDispatcherRule
import com.pizzza.pizzzaapp.core.ui.singleton.AppDataOrder
import com.pizzza.pizzzaapp.core.ui.singleton.GlobalUiStateManager
import com.pizzza.pizzzaapp.model.BranchModel
import com.pizzza.pizzzaapp.model.ProductModel
import com.pizzza.pizzzaapp.usecases.DataUseCase
import io.mockk.coEvery
import io.mockk.mockk
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue
import org.junit.Rule
import org.junit.Test

/** AppViewModel: carga inicial del menú y las sucursales al abrir la app. */
class AppViewModelTest {

    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    private val dataUseCase = mockk<DataUseCase>()
    private val global = GlobalUiStateManager()
    private val appDataOrder = AppDataOrder()
    private val viewModel = AppViewModel(dataUseCase, global, appDataOrder)

    private val state get() = appDataOrder.state.value

    private val pizza = ProductModel(uid = "p1", type = "1")
    private val extra = ProductModel(uid = "p2", type = "2")
    private val bebida = ProductModel(uid = "p3", type = "3")
    private val promo = ProductModel(uid = "p4", type = "4")
    private val envio = ProductModel(uid = "p5", type = "5")
    private val otro = ProductModel(uid = "p9", type = "9")
    private val menu = listOf(pizza, extra, bebida, promo, envio, otro)

    private fun branch(identifier: String) = BranchModel(
        nameBranch = "Sucursal $identifier", identifier = identifier, description = "",
        address = "", phone = "", latitude = "0", longitude = "0", uid = identifier,
    )

    @Test
    fun `syncProducts reparte el menu por tipo`() {
        coEvery { dataUseCase.getProducts() } returns menu
        coEvery { dataUseCase.getBranch() } returns listOf(branch("3"))

        viewModel.syncProducts()

        assertEquals(menu, state.products)
        assertEquals(listOf(pizza), state.pizzaProducts)
        assertEquals(listOf(extra, bebida), state.extraProducts)
        assertEquals(listOf(promo), state.promotionsProducts)
        assertEquals(listOf(envio), state.deliveryProducts)
    }

    @Test
    fun `syncProducts guarda las sucursales y elige la primera`() {
        coEvery { dataUseCase.getProducts() } returns menu
        coEvery { dataUseCase.getBranch() } returns listOf(branch("3"), branch("4"))

        viewModel.syncProducts()

        assertEquals(listOf(branch("3"), branch("4")), state.branches)
        assertEquals("3", state.branchId)
    }

    @Test
    fun `syncProducts sin sucursales usa la 1`() {
        appDataOrder.update { it.copy(branchId = "9") }
        coEvery { dataUseCase.getProducts() } returns menu
        coEvery { dataUseCase.getBranch() } returns emptyList()

        viewModel.syncProducts()

        assertTrue(state.branches.isEmpty())
        assertEquals("1", state.branchId)
    }

    @Test
    fun `syncProducts avisa que termino bien`() {
        coEvery { dataUseCase.getProducts() } returns menu
        coEvery { dataUseCase.getBranch() } returns emptyList()
        var result: Boolean? = null

        viewModel.syncProducts { result = it }

        assertEquals(true, result)
    }

    @Test
    fun `syncProducts con error no avisa, no cambia el estado y publica el error`() {
        coEvery { dataUseCase.getProducts() } throws RuntimeException("caído")
        var result: Boolean? = null

        viewModel.syncProducts { result = it }

        assertNull(result)
        assertTrue(state.products.isEmpty())
        assertTrue(global.uiState.value.error)
    }

    @Test
    fun `syncProducts no muestra el loader`() {
        val serverResponds = kotlinx.coroutines.CompletableDeferred<Unit>()
        coEvery { dataUseCase.getProducts() } coAnswers {
            serverResponds.await()
            menu
        }
        coEvery { dataUseCase.getBranch() } returns emptyList()

        viewModel.syncProducts()

        assertFalse(global.uiState.value.loading)
        serverResponds.complete(Unit)
    }
}
