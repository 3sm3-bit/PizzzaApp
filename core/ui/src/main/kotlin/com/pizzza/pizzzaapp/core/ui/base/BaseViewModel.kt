package com.pizzza.pizzzaapp.core.ui.base

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.pizzza.pizzzaapp.core.ui.singleton.GlobalUiStateManager
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.launch

/**
 * ViewModel base: lanza trabajo en [viewModelScope] y refleja loading/errores
 * en el [GlobalUiStateManager] que pinta [BaseActivity].
 *
 * No fija ningún dispatcher: las llamadas a `DataUseCase` son `suspend` y ya
 * se ejecutan fuera del hilo principal (Ktor y Room). Así, en los tests basta
 * con `Dispatchers.setMain(...)` (ver `MainDispatcherRule` en :core:testing).
 */
open class BaseViewModel(
    private val globalUiStateManager: GlobalUiStateManager? = null,
) : ViewModel() {

    /**
     * @param loading muestra el loader global mientras corre [func].
     * @param showInGlobalUi si es `false`, ni el loader ni el diálogo de error
     *   se muestran (trabajo en segundo plano; el error solo se registra).
     */
    protected fun execute(
        loading: Boolean = true,
        showInGlobalUi: Boolean = true,
        func: suspend () -> Unit,
    ) {
        val global = globalUiStateManager?.takeIf { showInGlobalUi }
        viewModelScope.launch {
            try {
                global?.updateUiState { it.copy(loading = loading, error = false) }
                func()
            } catch (ex: Exception) {
                if (ex is CancellationException) throw ex
                ex.printStackTrace()
                global?.updateUiState { it.copy(error = true, errorType = ex) }
            } finally {
                global?.updateUiState { it.copy(loading = false) }
            }
        }
    }
}
