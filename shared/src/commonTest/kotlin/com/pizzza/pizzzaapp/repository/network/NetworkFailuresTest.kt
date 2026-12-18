package com.pizzza.pizzzaapp.repository.network

import com.pizzza.pizzzaapp.repository.network.exception.ErrorNetwork
import com.pizzza.pizzzaapp.repository.network.exception.UiTayApiException
import com.pizzza.pizzzaapp.repository.network.model.LoginRequest
import com.pizzza.pizzzaapp.testing.FakeDataDataBase
import io.ktor.client.plugins.HttpRequestTimeoutException
import io.ktor.http.HttpMethod
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertTrue

/**
 * Fallos de conexión y respuestas que no se pueden leer: qué error recibe la app.
 * La conexión que falla la simula el servidor falso lanzando la excepción.
 */
class NetworkFailuresTest {

    private val server = FakeServer()
    private val network = server.dataNetwork(FakeDataDataBase())

    // region Sin conexión

    @Test
    fun sin_conexion_lanza_ErrorNetwork_y_no_envia_nada() = runTest {
        server.connected = false
        server.on(HttpMethod.Get, "/pizzzeria/branch", json = "[]")

        assertFailsWith<ErrorNetwork> { network.getBranches() }
        assertTrue(server.requests.isEmpty())
    }

    @Test
    fun sin_conexion_tampoco_se_envia_el_login() = runTest {
        server.connected = false
        server.on(HttpMethod.Post, "/services/user/login", json = "{}")

        assertFailsWith<ErrorNetwork> { network.login(LoginRequest("ana", "secreto")) }
        assertTrue(server.requests.isEmpty())
    }

    @Test
    fun al_volver_la_conexion_funciona_otra_vez() = runTest {
        server.on(HttpMethod.Get, "/pizzzeria/branch", json = """[{"identifier":"3"}]""")
        server.connected = false
        assertFailsWith<ErrorNetwork> { network.getBranches() }

        server.connected = true

        assertEquals("3", network.getBranches().single().identifier)
    }

    // endregion

    // region La conexión falla a mitad de camino

    @Test
    fun host_inalcanzable_es_ErrorNetwork() = runTest {
        server.onFailure(HttpMethod.Get, "/pizzzeria/branch", Exception("java.nio.channels.UnresolvedAddressException"))

        assertFailsWith<ErrorNetwork> { network.getBranches() }
    }

    @Test
    fun conexion_rechazada_es_ErrorNetwork() = runTest {
        server.onFailure(HttpMethod.Get, "/pizzzeria/branch", Exception("java.net.ConnectException: Failed to connect"))

        assertFailsWith<ErrorNetwork> { network.getBranches() }
    }

    @Test
    fun timeout_del_socket_es_ErrorNetwork() = runTest {
        server.onFailure(HttpMethod.Get, "/pizzzeria/branch", Exception("Socket timeout has expired"))

        assertFailsWith<ErrorNetwork> { network.getBranches() }
    }

    @Test
    fun timeout_de_la_peticion_es_ErrorNetwork() = runTest {
        server.onFailure(HttpMethod.Get, "/pizzzeria/branch", HttpRequestTimeoutException("https://api/pizzzeria/branch", 60_000))

        assertFailsWith<ErrorNetwork> { network.getBranches() }
    }

    @Test
    fun crear_el_pago_sin_red_tambien_es_ErrorNetwork() = runTest {
        server.onFailure(HttpMethod.Post, "/services/payment/create", Exception("java.net.ConnectException: Failed to connect"))

        assertFailsWith<ErrorNetwork> { network.createPaymentSession(100.0, "ana@correo.com", "G1") }
    }

    @Test
    fun crear_el_pago_con_otro_fallo_es_un_error_generico() = runTest {
        server.onFailure(HttpMethod.Post, "/services/payment/create", Exception("Connection reset by peer"))

        val error = assertFailsWith<UiTayApiException> { network.createPaymentSession(100.0, "ana@correo.com", "G1") }

        assertEquals(0, error.code)
    }

    @Test
    fun crear_el_pago_con_respuesta_ilegible_es_un_error_generico() = runTest {
        server.on(HttpMethod.Post, "/services/payment/create", json = "no es json")

        assertFailsWith<UiTayApiException> { network.createPaymentSession(100.0, "ana@correo.com", "G1") }
    }

    @Test
    fun otro_fallo_de_conexion_es_un_error_generico_con_su_mensaje() = runTest {
        server.onFailure(HttpMethod.Get, "/pizzzeria/branch", Exception("Connection reset by peer"))

        val error = assertFailsWith<UiTayApiException> { network.getBranches() }

        assertEquals(0, error.code)
        assertEquals("Error", error.title)
        assertEquals("Connection reset by peer", error.messageApi)
    }

    // endregion

    // region Respuestas 200 que no se pueden leer

    @Test
    fun json_roto_es_un_error_generico() = runTest {
        server.on(HttpMethod.Get, "/pizzzeria/branch", json = """[{"identifier":"3",""")

        val error = assertFailsWith<UiTayApiException> { network.getBranches() }

        assertEquals(0, error.code)
    }

    @Test
    fun objeto_donde_se_esperaba_una_lista_es_un_error_generico() = runTest {
        server.on(HttpMethod.Get, "/pizzzeria/products", json = """{"products":[]}""")

        val error = assertFailsWith<UiTayApiException> { network.syncProducts() }

        assertEquals(0, error.code)
    }

    @Test
    fun lista_vacia_no_es_error() = runTest {
        server.on(HttpMethod.Get, "/pizzzeria/products", json = "[]")

        assertTrue(network.syncProducts().isEmpty())
    }

    // endregion
}
