package com.pizzza.pizzzaapp.repository

import com.pizzza.pizzzaapp.model.ProductModel
import com.pizzza.pizzzaapp.model.UserModel
import com.pizzza.pizzzaapp.repository.db.entity.UserEntity
import com.pizzza.pizzzaapp.repository.db.toEntity
import com.pizzza.pizzzaapp.repository.db.toModel
import com.pizzza.pizzzaapp.repository.db.toProductEntityList
import com.pizzza.pizzzaapp.repository.db.toProductModelList
import com.pizzza.pizzzaapp.repository.network.model.BranchResponse
import com.pizzza.pizzzaapp.repository.network.model.LoginResponse
import com.pizzza.pizzzaapp.repository.network.model.OrderResponse
import com.pizzza.pizzzaapp.repository.network.model.ParentOrderResponse
import com.pizzza.pizzzaapp.repository.network.model.ProductResponse
import com.pizzza.pizzzaapp.repository.network.model.UserResponse
import com.pizzza.pizzzaapp.repository.network.model.loadOrder
import com.pizzza.pizzzaapp.repository.network.model.loadParentOrder
import com.pizzza.pizzzaapp.repository.network.model.toModelList
import com.pizzza.pizzzaapp.repository.network.manager.InstantSerializer
import kotlinx.datetime.Instant
import kotlinx.serialization.json.Json
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

/**
 * Conversiones entre respuestas del servidor, entidades de Room y modelos:
 * sobre todo los valores por defecto cuando el servidor manda null.
 */
class MappersTest {

    // region Respuestas del servidor → modelos

    @Test
    fun producto_con_nulls_usa_textos_vacios_y_activo() {
        val response = ProductResponse(
            nameProduct = null, type = null, price = null, tamanio = null, description = null,
            priceChosse = null, currency = null, currencySymbol = null, state = null, urlImg = null,
            uid = null, coverageLimitKm = null, deliveryPricePerKm = null, minimumDeliveryPrice = null,
            idProductPoster = null,
        )

        assertEquals(ProductModel(state = true), listOf(response).toModelList().single())
    }

    @Test
    fun producto_completo_conserva_sus_datos() {
        val response = ProductResponse(uid = "p1", nameProduct = "Pizza", type = "1", price = "100", state = false)

        val model = listOf(response).toModelList().single()

        assertEquals("p1", model.uid)
        assertEquals("Pizza", model.nameProduct)
        assertEquals("100", model.price)
        assertEquals(false, model.state)
    }

    @Test
    fun sucursal_con_nulls_usa_textos_vacios() {
        val response = BranchResponse(
            nameBranch = null, identifier = null, description = null, address = null, phone = null,
            latitude = null, longitude = null, uid = null, closesAt = null, opensAt = null,
        )

        val model = listOf(response).toModelList().single()

        assertEquals("", model.identifier)
        assertEquals("", model.opensAt)
        assertEquals("", model.closesAt)
    }

    @Test
    fun sucursal_conserva_su_horario() {
        val model = listOf(BranchResponse(identifier = "3", opensAt = "11:00", closesAt = "23:00")).toModelList().single()

        assertEquals("3", model.identifier)
        assertEquals("11:00", model.opensAt)
        assertEquals("23:00", model.closesAt)
    }

    @Test
    fun item_de_pedido_con_nulls_usa_los_valores_por_defecto() {
        val response = OrderResponse(
            uid = null, nameClient = null, quantity = null, type = null, symbol = null, nameProduct = null,
            tamanio = null, typeDough = null, cheeseFilledCrust = null, note = null, phone = null, price = null,
            priceTotal = null, state = null, date = null, address = null, reception = null, priceDelivery = null,
            priceChosse = null, idOrden = null, branchId = null, stage = null, userId = null, driverId = null,
            latitude = null, longitude = null, currentLatitude = null, currentLongitude = null, statePay = null,
            canal = null, idProductPoster = null,
        )

        val model = listOf(response).loadOrder().single()

        assertEquals("", model.ui)
        assertEquals("1", model.type)
        assertEquals("$", model.symbol)
        assertEquals("TRADICIONAL", model.typeDough)
        assertEquals("NO", model.cheeseFilledCrust)
        assertEquals("0", model.priceTotal)
        assertEquals("PENDIENTE", model.state)
        assertEquals("0", model.priceDelivery)
        assertEquals("1", model.branchId)
        assertEquals("1", model.stage)
        assertEquals("0", model.latitude)
        assertEquals("PENDIENTE", model.statePay)
        // Ojo: con null el canal queda "PENDIENTE", no "A1P9X2" como en OrderResponse.
        assertEquals("PENDIENTE", model.canal)
    }

    @Test
    fun pedido_general_con_nulls_usa_los_valores_por_defecto() {
        val response = ParentOrderResponse(
            uid = null, nameClient = null, description = null, price = null, phone = null, date = null,
            state = null, address = null, reception = null, symbol = null, branchId = null, stage = null,
            latitude = null, longitude = null, currentLatitude = null, currentLongitude = null,
            statePay = null, userId = null, driverId = null, orders = null,
        )

        val model = listOf(response).loadParentOrder().single()

        assertEquals("", model.uid)
        assertEquals("", model.state)
        assertEquals("$", model.symbol)
        assertEquals("1", model.branchId)
        assertEquals("PENDIENTE", model.statePay)
        assertEquals("0", model.userId)
        assertTrue(model.orders.isEmpty())
    }

    @Test
    fun pedido_general_convierte_sus_items() {
        val response = ParentOrderResponse(
            uid = "G1",
            orders = listOf(OrderResponse(uid = "i1", nameProduct = "Pizza"), OrderResponse(uid = "i2")),
        )

        val model = listOf(response).loadParentOrder().single()

        assertEquals("G1", model.uid)
        assertEquals(listOf("i1", "i2"), model.orders.map { it.ui })
        assertEquals("Pizza", model.orders.first().nameProduct)
    }

    // endregion

    // region Login

    @Test
    fun login_usa_user_o_si_no_userValid() {
        val conUser = LoginResponse(user = UserResponse(uid = "a"), userValid = UserResponse(uid = "b"))
        val soloValid = LoginResponse(userValid = UserResponse(uid = "b"))

        assertEquals("a", conUser.toUserModel().uid)
        assertEquals("b", soloValid.toUserModel().uid)
    }

    @Test
    fun login_usa_accessToken_o_si_esta_vacio_token() {
        assertEquals("access", LoginResponse(accessToken = "access", token = "viejo").finalToken)
        assertEquals("viejo", LoginResponse(accessToken = "", token = "viejo").finalToken)
        assertEquals("viejo", LoginResponse(accessToken = null, token = "viejo").finalToken)
        assertEquals("", LoginResponse(accessToken = null, token = null).finalToken)
    }

    @Test
    fun login_con_nulls_usa_cliente_area_1_y_textos_vacios() {
        val response = LoginResponse(
            user = UserResponse(
                uid = null, nameUser = null, names = null, lastName = null, document = null, email = null,
                phone = null, address = null, rol = null, area = null, longitude = null, latitude = null,
            ),
            accessToken = "access",
            refreshToken = null,
        )

        val user = response.toUserModel()

        assertEquals("", user.uid)
        assertEquals("", user.email)
        assertEquals("CLIENTE", user.rol)
        assertEquals("1", user.area)
        assertEquals("access", user.token)
        assertEquals("", user.refreshToken)
    }

    // endregion

    // region Room ↔ modelos

    private val user = UserModel(
        uid = "u1", nameUser = "ana", names = "Ana", lastName = "Pérez", document = "123",
        email = "ana@correo.com", phone = "555", address = "Calle 1", rol = "CLIENTE", area = "1",
        longitude = "-77", latitude = "-12", token = "access", refreshToken = "refresh",
    )

    @Test
    fun usuario_ida_y_vuelta_por_la_entidad_no_pierde_datos() {
        assertEquals(user, UserEntity.toEntity(user).toModel())
    }

    @Test
    fun usuario_la_entidad_guarda_cada_campo_en_su_lugar() {
        val entity = UserEntity.toEntity(user)

        assertEquals("ana@correo.com", entity.email)
        assertEquals("-12", entity.latitude)
        assertEquals("-77", entity.longitude)
        assertEquals("refresh", entity.refreshToken)
    }

    @Test
    fun producto_ida_y_vuelta_por_la_entidad_no_pierde_datos() {
        val product = ProductModel(
            uid = "p1", nameProduct = "Pizza", type = "1", price = "100", tamanio = "FAMILIAR",
            description = "rica", priceChosse = "20", currency = "MXN", currencySymbol = "$", state = false,
            urlImg = "https://img", coverageLimitKm = "5", deliveryPricePerKm = "10",
            minimumDeliveryPrice = "30", idProductPoster = "poster",
        )

        assertEquals(product, product.toEntity().toModel())
        assertEquals(listOf(product), listOf(product).toProductEntityList().toProductModelList())
    }

    // endregion

    // region InstantSerializer

    @Test
    fun fecha_ida_y_vuelta_por_json_no_cambia() {
        val instant = Instant.parse("2026-12-17T15:30:00Z")

        val json = Json.encodeToString(InstantSerializer, instant)

        assertEquals("\"2026-12-17T15:30:00Z\"", json)
        assertEquals(instant, Json.decodeFromString(InstantSerializer, json))
    }

    // endregion
}
