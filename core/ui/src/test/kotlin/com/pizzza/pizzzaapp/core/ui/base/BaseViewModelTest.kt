package com.pizzza.pizzzaapp.core.ui.base

import com.pizzza.pizzzaapp.core.testing.MainDispatcherRule
import com.pizzza.pizzzaapp.core.ui.singleton.GlobalUiStateManager
import com.pizzza.pizzzaapp.repository.network.exception.UiTayApiException
import com.pizzza.pizzzaapp.repository.network.exception.UnAuthorizedException
import kotlinx.coroutines.CompletableDeferred
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertIs
import kotlin.test.assertTrue
import org.junit.Rule
import org.junit.Test

class BaseViewModelTest {

    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    private val global = GlobalUiStateManager()

    /** BaseViewModel.execute es protected: se expone con una subclase de test. */
    private inner class TestViewModel : BaseViewModel(global) {
        fun run(loading: Boolean = true, showInGlobalUi: Boolean = true, block: suspend () -> Unit) =
            execute(loading = loading, showInGlobalUi = showInGlobalUi, func = block)
    }

    @Test
    fun `muestra el loader mientras trabaja y lo quita al terminar`() {
        val gate = CompletableDeferred<Unit>()
        val viewModel = TestViewModel()

        viewModel.run { gate.await() }
        assertEquals(BaseUiState(loading = true), global.uiState.value)

        gate.complete(Unit)
        assertEquals(BaseUiState(), global.uiState.value)
    }

    @Test
    fun `un error se publica en el estado global`() {
        val error = UiTayApiException(code = 500, title = "Error", messageApi = "falló")

        TestViewModel().run { throw error }

        val state = global.uiState.value
        assertTrue(state.error)
        assertFalse(state.loading)
        assertIs<UiTayApiException>(state.errorType)
    }

    @Test
    fun `con showInGlobalUi false no toca el estado global`() {
        TestViewModel().run(showInGlobalUi = false) { throw IllegalStateException("x") }

        assertEquals(BaseUiState(), global.uiState.value)
    }

    @Test
    fun `isUnauthorized reconoce el 401 y la sesion expirada`() {
        assertTrue(UnAuthorizedException().isUnauthorized())
        assertTrue(UiTayApiException(code = 401, title = "", messageApi = "").isUnauthorized())
        assertFalse(UiTayApiException(code = 500, title = "", messageApi = "").isUnauthorized())
        assertFalse(null.isUnauthorized())
    }
}
