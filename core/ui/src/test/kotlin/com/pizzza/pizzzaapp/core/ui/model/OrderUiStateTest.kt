package com.pizzza.pizzzaapp.core.ui.model

import com.pizzza.pizzzaapp.model.BranchModel
import com.pizzza.pizzzaapp.model.HomeDataModel
import com.pizzza.pizzzaapp.model.ProductModel
import kotlin.test.assertEquals
import org.junit.Test

/** Funciones de OrderUiState: precio de delivery y carga de datos del menú. */
class OrderUiStateTest {

    private fun delivery(price: String) = ProductModel(uid = "d$price", type = "5", price = price)

    private fun branch(identifier: String) = BranchModel(
        nameBranch = "Sucursal $identifier", identifier = identifier, description = "",
        address = "", phone = "", latitude = "0", longitude = "0", uid = identifier,
    )

    // region calculateDeliveryPrice

    @Test
    fun `al recoger en local el delivery cuesta 0`() {
        val state = OrderUiState(receptionMode = "RECOJO", serverCalculatedDeliveryPrice = 30.0)

        assertEquals(0.0, state.calculateDeliveryPrice())
    }

    @Test
    fun `a domicilio gana el precio calculado por el servidor`() {
        val state = OrderUiState(
            receptionMode = "DELIVERY",
            serverCalculatedDeliveryPrice = 30.0,
            selectedDeliveryProduct = delivery("50"),
            deliveryProducts = listOf(delivery("60")),
        )

        assertEquals(30.0, state.calculateDeliveryPrice())
    }

    @Test
    fun `sin precio del servidor usa el producto de delivery elegido`() {
        val state = OrderUiState(
            receptionMode = "DELIVERY",
            selectedDeliveryProduct = delivery("50"),
            deliveryProducts = listOf(delivery("60")),
        )

        assertEquals(50.0, state.calculateDeliveryPrice())
    }

    @Test
    fun `sin producto elegido usa el primer producto de delivery`() {
        val state = OrderUiState(receptionMode = "DELIVERY", deliveryProducts = listOf(delivery("60"), delivery("70")))

        assertEquals(60.0, state.calculateDeliveryPrice())
    }

    @Test
    fun `si el producto elegido no tiene precio valido pasa al primero de la lista`() {
        val state = OrderUiState(
            receptionMode = "DELIVERY",
            selectedDeliveryProduct = delivery("gratis"),
            deliveryProducts = listOf(delivery("60")),
        )

        assertEquals(60.0, state.calculateDeliveryPrice())
    }

    @Test
    fun `sin ningun dato usa 40`() {
        assertEquals(40.0, OrderUiState(receptionMode = "DELIVERY").calculateDeliveryPrice())
    }

    @Test
    fun `el modo por defecto es a domicilio`() {
        assertEquals(40.0, OrderUiState().calculateDeliveryPrice())
    }

    // endregion

    // region withHomeData

    private val pizza = ProductModel(uid = "p1", type = "1")
    private val extra = ProductModel(uid = "p2", type = "2")
    private val promo = ProductModel(uid = "p4", type = "4")
    private val envio = ProductModel(uid = "p5", type = "5")

    private fun homeData(branches: List<BranchModel>, defaultBranchId: String) = HomeDataModel(
        products = listOf(pizza, extra, promo, envio),
        pizzaProducts = listOf(pizza),
        extraProducts = listOf(extra),
        promotionsProducts = listOf(promo),
        deliveryProducts = listOf(envio),
        branches = branches,
        defaultBranchId = defaultBranchId,
    )

    @Test
    fun `withHomeData copia los productos de cada grupo`() {
        val state = OrderUiState().withHomeData(homeData(listOf(branch("3")), "3"))

        assertEquals(listOf(pizza, extra, promo, envio), state.products)
        assertEquals(listOf(pizza), state.pizzaProducts)
        assertEquals(listOf(extra), state.extraProducts)
        assertEquals(listOf(promo), state.promotionsProducts)
        assertEquals(listOf(envio), state.deliveryProducts)
    }

    @Test
    fun `withHomeData con sucursales las reemplaza y usa la sucursal por defecto`() {
        val previous = OrderUiState(branches = listOf(branch("9")), branchId = "9")

        val state = previous.withHomeData(homeData(listOf(branch("3"), branch("4")), "3"))

        assertEquals(listOf(branch("3"), branch("4")), state.branches)
        assertEquals("3", state.branchId)
    }

    @Test
    fun `withHomeData sin sucursales conserva las anteriores y la elegida`() {
        val previous = OrderUiState(branches = listOf(branch("9")), branchId = "9")

        val state = previous.withHomeData(homeData(emptyList(), "1"))

        assertEquals(listOf(branch("9")), state.branches)
        assertEquals("9", state.branchId)
    }

    @Test
    fun `withHomeData no toca el carrito ni la direccion`() {
        val item = OrderItem(id = "a", product = pizza)
        val previous = OrderUiState(cart = listOf(item), deliveryAddress = "Calle 1", receptionMode = "RECOJO")

        val state = previous.withHomeData(homeData(listOf(branch("3")), "3"))

        assertEquals(listOf(item), state.cart)
        assertEquals("Calle 1", state.deliveryAddress)
        assertEquals("RECOJO", state.receptionMode)
    }

    // endregion
}
