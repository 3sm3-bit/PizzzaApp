package com.pizzza.pizzzaapp.core.testing

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.TestDispatcher
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.setMain
import org.junit.rules.TestWatcher
import org.junit.runner.Description

/**
 * Reemplaza `Dispatchers.Main` (que no existe en la JVM) por un dispatcher de
 * test, para que `viewModelScope` funcione en los tests unitarios.
 *
 * ```
 * @get:Rule val mainDispatcherRule = MainDispatcherRule()
 * ```
 * Por defecto usa [UnconfinedTestDispatcher]: lo que lanza el ViewModel se
 * ejecuta en el acto. Pasa un `StandardTestDispatcher()` si quieres avanzar
 * el tiempo a mano con `advanceUntilIdle()`.
 */
@OptIn(ExperimentalCoroutinesApi::class)
class MainDispatcherRule(
    val testDispatcher: TestDispatcher = UnconfinedTestDispatcher(),
) : TestWatcher() {
    override fun starting(description: Description) {
        Dispatchers.setMain(testDispatcher)
    }

    override fun finished(description: Description) {
        Dispatchers.resetMain()
    }
}
