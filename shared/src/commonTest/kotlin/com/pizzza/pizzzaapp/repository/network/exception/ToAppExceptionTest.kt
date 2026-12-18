package com.pizzza.pizzzaapp.repository.network.exception

import io.ktor.client.plugins.HttpRequestTimeoutException
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlin.test.assertSame

/** toAppException: cómo cualquier error se convierte en un error de la app. */
class ToAppExceptionTest {

    @Test
    fun sin_red_por_direccion_no_resuelta_es_ErrorNetwork() {
        assertIs<ErrorNetwork>(RuntimeException("java.nio.channels.UnresolvedAddressException").toAppException())
    }

    @Test
    fun sin_red_por_conexion_rechazada_es_ErrorNetwork() {
        assertIs<ErrorNetwork>(RuntimeException("ConnectException: Failed to connect").toAppException())
    }

    @Test
    fun timeout_de_socket_es_ErrorNetwork_sin_importar_mayusculas() {
        assertIs<ErrorNetwork>(RuntimeException("Socket Timeout has expired").toAppException())
    }

    @Test
    fun timeout_de_la_peticion_de_ktor_es_ErrorNetwork() {
        assertIs<ErrorNetwork>(HttpRequestTimeoutException("https://api/pedidos", 60_000).toAppException())
    }

    @Test
    fun timeout_de_conexion_es_ErrorNetwork() {
        assertIs<ErrorNetwork>(RuntimeException("Connect timeout has expired [url=https://api]").toAppException())
    }

    @Test
    fun los_errores_propios_de_la_app_se_devuelven_tal_cual() {
        val api = UiTayApiException(code = 500, title = "Error", messageApi = "falló")
        val unauthorized = UnAuthorizedException()
        val network = ErrorNetwork()

        assertSame(api, api.toAppException())
        assertSame(unauthorized, unauthorized.toAppException())
        assertSame(network, network.toAppException())
    }

    @Test
    fun otro_error_se_convierte_en_UiTayApiException_con_codigo_0() {
        val result = assertIs<UiTayApiException>(IllegalStateException("algo raro").toAppException())

        assertEquals(0, result.code)
        assertEquals("Error", result.title)
        assertEquals("algo raro", result.messageApi)
    }

    @Test
    fun otro_error_sin_mensaje_dice_error_desconocido() {
        val result = assertIs<UiTayApiException>(IllegalStateException().toAppException())

        assertEquals("Error desconocido", result.messageApi)
    }
}
