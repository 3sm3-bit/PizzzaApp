package com.pizzza.pizzzaapp.core.ui.singleton

import com.pizzza.pizzzaapp.core.ui.base.BaseUiState
import com.pizzza.pizzzaapp.core.ui.model.OrderUiState
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue
import org.junit.Test

/** AppDataOrder y GlobalUiStateManager: estados compartidos de la app. */
class SingletonsTest {

    // region AppDataOrder

    @Test
    fun `AppDataOrder empieza con el estado inicial y los guards libres`() {
        val order = AppDataOrder()

        assertEquals(OrderUiState(), order.state.value)
        assertFalse(order.isStartingPayment.get())
        assertFalse(order.isConfirmingOrder.get())
    }

    @Test
    fun `update aplica el cambio sobre el estado actual`() {
        val order = AppDataOrder()

        order.update { it.copy(branchId = "3") }
        order.update { it.copy(initialTab = 2) }

        assertEquals("3", order.state.value.branchId)
        assertEquals(2, order.state.value.initialTab)
    }

    @Test
    fun `reset vuelve al estado inicial`() {
        val order = AppDataOrder()
        order.update { it.copy(branchId = "3", deliveryAddress = "Calle 1", pendingOrderUid = "G1") }

        order.reset()

        assertEquals(OrderUiState(), order.state.value)
    }

    @Test
    fun `reset no libera los guards de pago en curso`() {
        val order = AppDataOrder()
        order.isStartingPayment.set(true)
        order.isConfirmingOrder.set(true)

        order.reset()

        assertTrue(order.isStartingPayment.get())
        assertTrue(order.isConfirmingOrder.get())
    }

    // endregion

    // region GlobalUiStateManager

    @Test
    fun `GlobalUiStateManager empieza sin loader ni error`() {
        assertEquals(BaseUiState(), GlobalUiStateManager().uiState.value)
    }

    @Test
    fun `updateUiState aplica el cambio sobre el estado actual`() {
        val manager = GlobalUiStateManager()
        val error = IllegalStateException("x")

        manager.updateUiState { it.copy(loading = true) }
        manager.updateUiState { it.copy(error = true, errorType = error) }

        assertEquals(BaseUiState(loading = true, error = true, errorType = error), manager.uiState.value)
    }

    // endregion
}
