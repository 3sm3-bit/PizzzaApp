package com.pizzza.pizzzaapp.core.testing

import com.pizzza.pizzzaapp.repository.utils.ConnectivityManager

/** Conectividad controlable desde el test (para probar el error sin red). */
class FakeConnectivityManager(var connected: Boolean = true) : ConnectivityManager {
    override fun isConnected(): Boolean = connected
}
