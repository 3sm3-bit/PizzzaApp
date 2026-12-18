package com.pizzza.pizzzaapp.core.ui.singleton

import androidx.compose.runtime.staticCompositionLocalOf
import com.pizzza.pizzzaapp.core.ui.model.OrderUiState
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import java.util.concurrent.atomic.AtomicBoolean

val LocalAppDataOrder = staticCompositionLocalOf<AppDataOrder> {
    error("No AppDataOrder provided")
}

class AppDataOrder {
    private val _state = MutableStateFlow(OrderUiState())

    /**
     * Evitan que un doble toque cree o confirme dos pedidos en el servidor.
     * Viven aquí (instancia única en Koin) y no en CartViewModel porque
     * MainActivity (deep link de pago) y PaymentWebView usan CartViewModel distintos.
     * No se reinician en [reset]: solo se liberan al terminar la petición.
     */
    val isStartingPayment = AtomicBoolean(false)
    val isConfirmingOrder = AtomicBoolean(false)
    val state: StateFlow<OrderUiState> = _state.asStateFlow()

    fun update(block: (OrderUiState) -> OrderUiState) {
        _state.update(block)
    }

    fun reset() {
        _state.update { OrderUiState() }
    }
}
