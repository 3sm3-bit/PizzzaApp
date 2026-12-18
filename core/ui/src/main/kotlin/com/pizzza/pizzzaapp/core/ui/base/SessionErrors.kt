package com.pizzza.pizzzaapp.core.ui.base

import com.pizzza.pizzzaapp.core.ui.R
import com.pizzza.pizzzaapp.core.ui.singleton.AppDataOrder
import com.pizzza.pizzzaapp.repository.network.exception.UiTayApiException
import com.pizzza.pizzzaapp.repository.network.exception.UnAuthorizedException
import com.pizzza.pizzzaapp.usecases.DataUseCase

/** `true` si el error significa que la sesión expiró (401). */
fun Throwable?.isUnauthorized(): Boolean =
    this is UnAuthorizedException || (this is UiTayApiException && code == 401)

/** Imagen, título y mensaje del diálogo de error que muestra [BaseActivity]. */
fun Throwable.mapperError(): Triple<Int, String, String> = when {
    isUnauthorized() -> Triple(
        R.drawable.ic_pizzza,
        "Sesión Expirada",
        "Tu sesión ha caducado. Por favor, vuelve a iniciar sesión."
    )
    this is UiTayApiException -> Triple(
        R.drawable.ic_pizzza,
        title.ifEmpty { "Error" },
        messageApi.ifEmpty { "Ocurrió un error inesperado" }
    )
    else -> Triple(
        R.drawable.ic_pizzza,
        "Error",
        message ?: "Ocurrió un error inesperado"
    )
}

/**
 * Borra la sesión cuando expira: usuario local y estado del pedido.
 * [BaseActivity] la usa antes de reiniciar la app; se puede probar sin Activity.
 */
class SessionCleaner(
    private val dataUseCase: DataUseCase,
    private val appDataOrder: AppDataOrder,
) {
    suspend fun clear() {
        try {
            dataUseCase.logout()
        } catch (e: Exception) {
            e.printStackTrace()
        }
        appDataOrder.reset()
    }
}
