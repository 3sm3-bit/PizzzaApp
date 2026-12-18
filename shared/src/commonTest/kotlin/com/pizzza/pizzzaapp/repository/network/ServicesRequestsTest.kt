package com.pizzza.pizzzaapp.repository.network

import com.pizzza.pizzzaapp.model.UserModel
import com.pizzza.pizzzaapp.repository.network.model.ConfirmOrderRequest
import com.pizzza.pizzzaapp.repository.network.model.LoginRequest
import com.pizzza.pizzzaapp.repository.network.model.OrderResponse
import com.pizzza.pizzzaapp.repository.network.model.UserResponse
import com.pizzza.pizzzaapp.testing.FakeDataDataBase
import io.ktor.http.HttpMethod
import kotlinx.coroutines.test.runTest
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import kotlinx.serialization.json.long
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.test.assertTrue

/**
 * Cada servicio contra un servidor simulado (Ktor MockEngine): qué método, ruta,
 * headers y cuerpo envía la app, y cómo lee la respuesta.
 * Se prueban las clases reales DataNetwork, KmmService y createHttpClient.
 */
class ServicesRequestsTest {

    private val server = FakeServer()
    private val database = FakeDataDataBase()
    private val network = server.dataNetwork(database)

    private fun loggedIn(token: String = "access") {
        database.user = UserModel(
            uid = "u1", nameUser = "ana", names = "Ana", lastName = "Pérez", document = "",
            email = "ana@correo.com", phone = "", address = "", rol = "CLIENTE", area = "1",
            longitude = "", latitude = "", token = token,
        )
    }

    private fun JsonElement.text(field: String) = jsonObject.getValue(field).jsonPrimitive.content

    private fun assertSentToken(token: String) {
        assertEquals(token, server.request.headers["x-token"])
        assertEquals("Bearer $token", server.request.headers["Authorization"])
    }

    private fun assertNoToken() {
        assertNull(server.request.headers["x-token"])
        assertNull(server.request.headers["Authorization"])
    }

    // region Token en los headers

    @Test
    fun con_sesion_envia_el_token_en_x_token_y_Authorization() = runTest {
        loggedIn(token = "abc123")
        server.on(HttpMethod.Get, "/pizzzeria/order/generalOrder/user/hoy/u1", json = "[]")

        network.loadParentOrder("u1")

        assertSentToken("abc123")
    }

    @Test
    fun sin_sesion_no_envia_token() = runTest {
        server.on(HttpMethod.Get, "/pizzzeria/order/generalOrder/user/hoy/u1", json = "[]")

        network.loadParentOrder("u1")

        assertNoToken()
    }

    @Test
    fun con_token_vacio_no_envia_token() = runTest {
        loggedIn(token = "")
        server.on(HttpMethod.Get, "/pizzzeria/order/generalOrder/user/hoy/u1", json = "[]")

        network.loadParentOrder("u1")

        assertNoToken()
    }

    // endregion

    // region Menú y sucursales

    @Test
    fun syncProducts_lee_el_menu_y_no_envia_token() = runTest {
        loggedIn()
        server.on(
            HttpMethod.Get, "/pizzzeria/products",
            json = """
                [
                  {"uid":"p1","nameProduct":"Pizza","type":"1","price":"100","PriceChosse":"20",
                   "state":true,"currencySymbol":"$","campoNuevo":"se ignora"},
                  {"uid":"p2","nameProduct":null,"type":null,"price":null,"state":null}
                ]
            """.trimIndent(),
        )

        val products = network.syncProducts()

        assertEquals("GET", server.request.method.value)
        assertNoToken()
        assertEquals(listOf("p1", "p2"), products.map { it.uid })
        assertEquals("Pizza", products[0].nameProduct)
        assertEquals("100", products[0].price)
        // El borde llega como "PriceChosse" (con mayúscula).
        assertEquals("20", products[0].priceChosse)
        assertEquals("", products[1].nameProduct)
        assertEquals("", products[1].type)
        assertTrue(products[1].state)
    }

    @Test
    fun getBranches_lee_sucursales_y_horarios() = runTest {
        server.on(
            HttpMethod.Get, "/pizzzeria/branch",
            json = """[{"identifier":"3","nameBranch":"Centro","opensAt":"11:00","closesAt":"23:00","latitude":"-12"}]""",
        )

        val branch = network.getBranches().single()

        assertNoToken()
        assertEquals("3", branch.identifier)
        assertEquals("Centro", branch.nameBranch)
        assertEquals("11:00", branch.opensAt)
        assertEquals("23:00", branch.closesAt)
        assertEquals("", branch.phone)
    }

    // endregion

    // region Pedidos

    @Test
    fun loadParentOrder_lee_pedidos_con_sus_items() = runTest {
        loggedIn()
        server.on(
            HttpMethod.Get, "/pizzzeria/order/generalOrder/user/hoy/u1",
            json = """
                [{"uid":"G1","state":"LISTO","priceTotal":"265","reception":"DELIVERY",
                  "orders":[{"uid":"i1","nameProduct":"Pizza","quantity":"2"},{"uid":"i2"}]}]
            """.trimIndent(),
        )

        val order = network.loadParentOrder("u1").single()

        assertEquals("GET", server.request.method.value)
        assertEquals("G1", order.uid)
        assertEquals("LISTO", order.state)
        // El total llega como "priceTotal" y la app lo guarda en price.
        assertEquals("265", order.price)
        assertEquals(listOf("i1", "i2"), order.orders.map { it.ui })
        assertEquals("2", order.orders[0].quantity)
        assertEquals("TRADICIONAL", order.orders[1].typeDough)
    }

    @Test
    fun getOrderById_lee_un_pedido() = runTest {
        loggedIn()
        server.on(HttpMethod.Get, "/pizzzeria/order/generalOrder/G1", json = """{"uid":"G1","state":"CONFIRMADO"}""")

        val order = network.getOrderById("G1")

        assertSentToken("access")
        assertEquals("G1", order.uid)
        assertEquals("CONFIRMADO", order.state)
        assertTrue(order.orders.isEmpty())
    }

    @Test
    fun deleteGeneralOrder_usa_DELETE_y_devuelve_el_texto() = runTest {
        loggedIn()
        server.onText(HttpMethod.Delete, "/pizzzeria/order/generalOrder/G1", text = "Orden eliminada")

        val result = network.deleteGeneralOrder("G1")

        assertEquals("DELETE", server.request.method.value)
        assertSentToken("access")
        assertEquals("Orden eliminada", result)
    }

    @Test
    fun createOrderMobile_envia_los_items_y_lee_el_pedido_general() = runTest {
        loggedIn()
        server.on(
            HttpMethod.Post, "/pizzzeria/order/mobile",
            json = """{"ok":true,"mensaje":"creada","count":2,"ordenGeneral":{"uid":"G1"},"orders":[]}""",
        )
        val items = listOf(
            OrderResponse(uid = "i1", nameProduct = "Pizza", quantity = "2", priceTotal = "265", reception = "DELIVERY"),
            OrderResponse(uid = "i2", nameProduct = "Refresco", quantity = "1"),
        )

        val response = network.createOrderMobile(items)

        assertEquals("POST", server.request.method.value)
        assertSentToken("access")
        val sent = server.request.json().jsonArray
        assertEquals(2, sent.size)
        assertEquals("Pizza", sent[0].text("nameProduct"))
        assertEquals("265", sent[0].text("priceTotal"))
        assertEquals("DELIVERY", sent[0].text("reception"))
        // encodeDefaults: también viaja el canal por defecto.
        assertEquals("A1P9X2", sent[1].text("canal"))
        assertTrue(response.ok)
        assertEquals("G1", response.ordenGeneral?.uid)
    }

    @Test
    fun confirmOrderMobile_usa_PUT_con_estado_y_pago() = runTest {
        loggedIn()
        server.on(HttpMethod.Put, "/pizzzeria/order/mobile/G1/confirm", json = """{"ok":true}""")

        val response = network.confirmOrderMobile("G1", ConfirmOrderRequest(state = "CONFIRMADO", statePay = "PAGADO"))

        assertEquals("PUT", server.request.method.value)
        assertSentToken("access")
        assertEquals("CONFIRMADO", server.request.json().text("state"))
        assertEquals("PAGADO", server.request.json().text("statePay"))
        assertTrue(response.ok)
    }

    @Test
    fun createOrder_envia_los_items_y_devuelve_la_respuesta() = runTest {
        loggedIn()
        server.onText(HttpMethod.Post, "/pizzzeria/order", text = "Orden creada")

        val result = network.createOrder(listOf(OrderResponse(uid = "i1")))

        assertEquals("POST", server.request.method.value)
        assertSentToken("access")
        assertEquals("i1", server.request.json().jsonArray[0].text("uid"))
        assertEquals("Orden creada", result)
    }

    // endregion

    // region Delivery y pago

    @Test
    fun calculatePriceDelivery_envia_sucursal_y_coordenadas() = runTest {
        loggedIn()
        server.onText(HttpMethod.Post, "/pizzzeria/calculateprinedelivery", text = "35")

        val price = network.calculatePriceDelivery("2", "-12.1", "-77.0")

        assertSentToken("access")
        val body = server.request.json()
        assertEquals("2", body.text("branchId"))
        assertEquals("-12.1", body.text("latitude"))
        assertEquals("-77.0", body.text("longitude"))
        assertEquals("35", price)
    }

    @Test
    fun calculatePriceDelivery_quita_comillas_y_espacios_de_la_respuesta() = runTest {
        server.onText(HttpMethod.Post, "/pizzzeria/calculateprinedelivery", text = "  \"42.5\"\n")

        assertEquals("42.5", network.calculatePriceDelivery("2", "0", "0"))
    }

    @Test
    fun createPaymentSession_envia_el_monto_en_centavos_y_las_urls() = runTest {
        loggedIn()
        server.on(
            HttpMethod.Post, "/services/payment/create",
            json = """{"ok":true,"url":"https://checkout/abc","sessionId":"cs_1"}""",
        )

        val url = network.createPaymentSession(amount = 300.5, email = "ana@correo.com", orderId = "G1")

        assertSentToken("access")
        val body = server.request.json()
        assertEquals(30050L, body.jsonObject.getValue("amount").jsonPrimitive.long)
        assertEquals("mxn", body.text("currency"))
        assertEquals("G1", body.text("orderId"))
        assertEquals("ana@correo.com", body.text("customerEmail"))
        assertEquals("https://pizzzaapp.com/success?orderId=G1", body.text("successUrl"))
        assertEquals("https://pizzzaapp.com/cancel?orderId=G1", body.text("cancelUrl"))
        assertEquals("pizzitas://payment/success", body.text("appSuccessUrl"))
        assertEquals("pizzitas://payment/cancel", body.text("appCancelUrl"))
        assertEquals("https://checkout/abc", url)
    }

    @Test
    fun createPaymentSession_sin_url_devuelve_texto_vacio() = runTest {
        server.on(HttpMethod.Post, "/services/payment/create", json = """{"ok":false,"error":"tarjeta rechazada"}""")

        assertEquals("", network.createPaymentSession(100.0, "ana@correo.com", "G1"))
    }

    // endregion

    // region Usuario

    @Test
    fun login_envia_credenciales_sin_token_y_lee_la_sesion() = runTest {
        loggedIn(token = "viejo")
        server.on(
            HttpMethod.Post, "/services/user/login",
            json = """
                {"user":{"uid":"u1","nameUser":"ana","names":"Ana","rol":"CLIENTE","email":"ana@correo.com"},
                 "accessToken":"nuevo","refreshToken":"r1"}
            """.trimIndent(),
        )

        val response = network.login(LoginRequest(nameUser = "ana", password = "secreto"))

        assertEquals("POST", server.request.method.value)
        assertNoToken()
        assertEquals("ana", server.request.json().text("nameUser"))
        assertEquals("secreto", server.request.json().text("password"))
        val user = response.toUserModel()
        assertEquals("u1", user.uid)
        assertEquals("CLIENTE", user.rol)
        assertEquals("nuevo", user.token)
        assertEquals("r1", user.refreshToken)
    }

    @Test
    fun login_lee_userValid_y_token_si_el_servidor_responde_asi() = runTest {
        server.on(
            HttpMethod.Post, "/services/user/login",
            json = """{"userValid":{"uid":"u2","rol":"ADMIN"},"token":"t2"}""",
        )

        val user = network.login(LoginRequest("ana", "secreto")).toUserModel()

        assertEquals("u2", user.uid)
        assertEquals("ADMIN", user.rol)
        assertEquals("t2", user.token)
    }

    @Test
    fun registerUser_envia_el_usuario_sin_token() = runTest {
        server.onText(HttpMethod.Post, "/services/user", text = "Usuario creado")

        val result = network.registerUser(
            UserResponse(nameUser = "ana", names = "Ana", email = "ana@correo.com", password = "secreto", phone = "+525512345678"),
        )

        assertEquals("POST", server.request.method.value)
        assertTrue(server.request.path.endsWith("/services/user"))
        assertNoToken()
        val body = server.request.json()
        assertEquals("ana", body.text("nameUser"))
        assertEquals("+525512345678", body.text("phone"))
        assertEquals("CLIENTE", body.text("rol"))
        assertEquals("Usuario creado", result)
    }

    @Test
    fun deleteUser_usa_DELETE_con_token() = runTest {
        loggedIn()
        server.onText(HttpMethod.Delete, "/services/user/u1", text = "Usuario eliminado")

        val result = network.deleteUser("u1")

        assertEquals("DELETE", server.request.method.value)
        assertSentToken("access")
        assertEquals("Usuario eliminado", result)
    }

    @Test
    fun refreshToken_envia_el_refresh_y_lee_los_nuevos_tokens() = runTest {
        server.on(HttpMethod.Post, "/services/user/refresh", json = """{"token":"t2","refreshToken":"r2"}""")

        val response = network.refreshToken("r1")

        assertEquals("r1", server.request.json().text("refreshToken"))
        assertEquals("t2", response.token)
        assertEquals("r2", response.refreshToken)
    }

    // endregion
}
