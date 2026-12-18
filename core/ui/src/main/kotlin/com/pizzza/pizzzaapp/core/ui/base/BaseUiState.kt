package com.pizzza.pizzzaapp.core.ui.base

/**
 * Estado global de la UI que pinta [BaseActivity]: loader y diálogo de error.
 *
 * Es inmutable (`val`) para que dos estados iguales sean iguales con `==`
 * (necesario para comparar estados en los tests). Se actualiza con
 * `copy(...)` dentro de `GlobalUiStateManager.updateUiState { }`.
 */
data class BaseUiState(
    val loading: Boolean = false,
    val error: Boolean = false,
    /** Excepción del último error; solo tiene valor cuando [error] es `true`. */
    val errorType: Throwable? = null,
)
