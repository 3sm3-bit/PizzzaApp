package com.pizzza.pizzzaapp.repository.network

import com.pizzza.pizzzaapp.repository.di.createHttpClient
import com.pizzza.pizzzaapp.repository.utils.ConnectivityManager
import com.pizzza.pizzzaapp.usecases.network.IDataDataBase
import io.ktor.client.engine.mock.MockEngine
import io.ktor.client.engine.mock.respond
import io.ktor.client.engine.mock.toByteArray
import io.ktor.http.Headers
import io.ktor.http.HttpHeaders
import io.ktor.http.HttpMethod
import io.ktor.http.HttpStatusCode
import io.ktor.http.headersOf
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonElement

/**
 * Servidor simulado con Ktor MockEngine. Responde según método y ruta, y guarda
 * cada petición recibida para comprobar qué envió la app.
 *
 * ```
 * val server = FakeServer()
 * server.on(HttpMethod.Get, "/pizzzeria/branch", json = """[{"identifier":"3"}]""")
 * val network = server.dataNetwork(database)   // DataNetwork + KmmService + HttpClient reales
 * ```
 * La ruta se compara con el final de la URL, así no depende del BASE_URL.
 */
class FakeServer {

    /** Una petición tal como la recibió el servidor. */
    data class Request(val method: HttpMethod, val path: String, val headers: Headers, val body: String) {
        /** El cuerpo leído como JSON. */
        fun json(): JsonElement = Json.parseToJsonElement(body)
    }

    private class Reply(
        val status: HttpStatusCode,
        val body: String,
        val contentType: String,
        val error: Throwable?,
    )

    private val routes = mutableListOf<Triple<HttpMethod, String, Reply>>()

    /** Peticiones recibidas, en orden. */
    val requests = mutableListOf<Request>()

    /** La única petición recibida (falla si hubo cero o más de una). */
    val request: Request get() = requests.single()

    /** Simula si el teléfono tiene conexión (lo lee el cliente antes de cada petición). */
    var connected = true

    /** Responde con JSON. */
    fun on(method: HttpMethod, path: String, json: String, status: HttpStatusCode = HttpStatusCode.OK) =
        add(method, path, Reply(status, json, "application/json", null))

    /** Responde con texto plano. */
    fun onText(method: HttpMethod, path: String, text: String, status: HttpStatusCode = HttpStatusCode.OK) =
        add(method, path, Reply(status, text, "text/plain", null))

    /** Responde solo con un código de estado y un cuerpo opcional. */
    fun onStatus(method: HttpMethod, path: String, status: HttpStatusCode, json: String = "") =
        add(method, path, Reply(status, json, "application/json", null))

    /** En vez de responder, la conexión falla con [error] (timeout, host inalcanzable…). */
    fun onFailure(method: HttpMethod, path: String, error: Throwable) =
        add(method, path, Reply(HttpStatusCode.OK, "", "", error))

    private fun add(method: HttpMethod, path: String, reply: Reply) {
        routes.removeAll { it.first == method && it.second == path }
        routes += Triple(method, path, reply)
    }

    val engine = MockEngine { request ->
        val path = request.url.encodedPath
        requests += Request(request.method, path, request.headers, request.body.toByteArray().decodeToString())

        val reply = routes
            .filter { (method, route, _) -> method == request.method && path.endsWith(route) }
            .maxByOrNull { it.second.length }
            ?.third
            // AssertionError no es Exception: apiCall no la convierte y el test falla con este mensaje.
            ?: throw AssertionError("FakeServer: no hay respuesta configurada para ${request.method.value} $path")

        reply.error?.let { throw it }
        respond(
            content = reply.body,
            status = reply.status,
            headers = headersOf(HttpHeaders.ContentType, reply.contentType),
        )
    }

    private val connectivity = object : ConnectivityManager {
        override fun isConnected() = connected
    }

    /** La capa de servicios real (DataNetwork → KmmService → HttpClient de la app) contra este servidor. */
    fun dataNetwork(database: IDataDataBase): DataNetwork =
        DataNetwork(KmmService(createHttpClient(connectivity, engine)), database)
}
