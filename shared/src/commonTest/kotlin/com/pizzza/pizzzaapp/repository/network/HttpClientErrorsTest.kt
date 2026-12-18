package com.pizzza.pizzzaapp.repository.network

import com.pizzza.pizzzaapp.repository.di.createHttpClient
import com.pizzza.pizzzaapp.repository.network.exception.ErrorNetwork
import com.pizzza.pizzzaapp.repository.network.exception.UiTayApiException
import com.pizzza.pizzzaapp.repository.network.exception.UnAuthorizedException
import com.pizzza.pizzzaapp.repository.utils.ConnectivityManager
import io.ktor.client.engine.mock.MockEngine
import io.ktor.client.engine.mock.respond
import io.ktor.http.HttpStatusCode
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith

/**
 * Prueba la configuración real del HttpClient (createHttpClient) con un
 * MockEngine: cómo se traducen los errores HTTP a excepciones de la app.
 */
class HttpClientErrorsTest {

    private class Connectivity(var connected: Boolean = true) : ConnectivityManager {
        override fun isConnected() = connected
    }

    private fun service(status: HttpStatusCode, body: String = "", connected: Boolean = true): KmmService {
        val engine = MockEngine { respond(content = body, status = status) }
        return KmmService(createHttpClient(Connectivity(connected), engine))
    }

    @Test
    fun un_401_lanza_UnAuthorizedException() = runTest {
        assertFailsWith<UnAuthorizedException> {
            service(HttpStatusCode.Unauthorized).getBranches()
        }
    }

    @Test
    fun un_500_lanza_UiTayApiException_con_mensaje_generico() = runTest {
        val error = assertFailsWith<UiTayApiException> {
            service(HttpStatusCode.InternalServerError).getBranches()
        }
        assertEquals(500, error.code)
        assertEquals("Ocurrió un error", error.title)
    }

    @Test
    fun sin_conexion_lanza_ErrorNetwork() = runTest {
        assertFailsWith<ErrorNetwork> {
            service(HttpStatusCode.OK, connected = false).getBranches()
        }
    }
}
