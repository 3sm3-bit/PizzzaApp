package com.pizzza.pizzzaapp.usecases

import com.pizzza.pizzzaapp.model.BranchModel
import com.pizzza.pizzzaapp.model.ProductModel
import com.pizzza.pizzzaapp.model.UserModel
import com.pizzza.pizzzaapp.repository.network.model.ConfirmOrderRequest
import com.pizzza.pizzzaapp.repository.network.model.CreateOrderMobileResponse
import com.pizzza.pizzzaapp.repository.network.model.LoginRequest
import com.pizzza.pizzzaapp.repository.network.model.LoginResponse
import com.pizzza.pizzzaapp.testing.FakeDataDataBase
import com.pizzza.pizzzaapp.testing.FakeDataNetwork
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertNull
import kotlin.test.assertSame
import kotlin.test.assertTrue

/**
 * DataUseCase con red y base de datos falsas (sus dependencias son interfaces).
 * Corre en Android y en iOS: los nombres no llevan espacios porque Kotlin/Native
 * no admite nombres de función entre comillas invertidas.
 */
class DataUseCaseTest {

    private val network = FakeDataNetwork()
    private val database = FakeDataDataBase()
    private val useCase = DataUseCase(network, database)

    private val pizza = ProductModel(uid = "p1", type = "1")
    private val extra = ProductModel(uid = "p2", type = "2")
    private val bebida = ProductModel(uid = "p3", type = "3")
    private val promo = ProductModel(uid = "p4", type = "4")
    private val envio = ProductModel(uid = "p5", type = "5")
    private val menu = listOf(pizza, extra, bebida, promo, envio)

    private fun branch(identifier: String) = BranchModel(
        nameBranch = "Sucursal $identifier", identifier = identifier, description = "",
        address = "", phone = "", latitude = "0", longitude = "0", uid = identifier,
    )

    private fun user(token: String = "access") = UserModel(
        uid = "u1", nameUser = "ana", names = "Ana", lastName = "Pérez", document = "",
        email = "ana@correo.com", phone = "", address = "", rol = "CLIENTE", area = "1",
        longitude = "", latitude = "", token = token,
    )

    private fun callsTo(name: String) = network.calls.count { it == name }

    // region syncProducts / getProducts

    @Test
    fun syncProducts_reemplaza_la_base_local_con_lo_del_servidor() = runTest {
        database.products += ProductModel(uid = "viejo")
        network.onSyncProducts = { menu }

        val result = useCase.syncProducts()

        assertEquals(menu, result)
        assertEquals(menu, database.getProducts())
    }

    @Test
    fun syncProducts_vacio_no_borra_la_base_local() = runTest {
        val viejo = ProductModel(uid = "viejo")
        database.products += viejo
        network.onSyncProducts = { emptyList() }

        val result = useCase.syncProducts()

        assertTrue(result.isEmpty())
        assertEquals(listOf(viejo), database.getProducts())
    }

    @Test
    fun syncProducts_con_error_lo_propaga_y_no_toca_la_base() = runTest {
        val viejo = ProductModel(uid = "viejo")
        database.products += viejo
        network.onSyncProducts = { throw RuntimeException("caído") }

        assertFailsWith<RuntimeException> { useCase.syncProducts() }
        assertEquals(listOf(viejo), database.getProducts())
    }

    @Test
    fun getProducts_siempre_pide_al_servidor_aunque_haya_datos_locales() = runTest {
        database.products += pizza
        network.onSyncProducts = { menu }

        val result = useCase.getProducts()

        assertEquals(menu, result)
        assertEquals(1, callsTo("syncProducts"))
    }

    // endregion

    // region loadHomeDataFromLocal

    @Test
    fun loadHomeData_con_productos_locales_no_va_al_servidor_por_ellos() = runTest {
        database.products += menu
        network.onGetBranches = { listOf(branch("3")) }

        val data = useCase.loadHomeDataFromLocal()

        assertEquals(menu, data.products)
        assertEquals(0, callsTo("syncProducts"))
    }

    @Test
    fun loadHomeData_sin_productos_locales_los_sincroniza() = runTest {
        network.onSyncProducts = { menu }

        val data = useCase.loadHomeDataFromLocal()

        assertEquals(menu, data.products)
        assertEquals(menu, database.getProducts())
    }

    @Test
    fun loadHomeData_si_falla_la_sincronizacion_devuelve_menu_vacio() = runTest {
        network.onSyncProducts = { throw RuntimeException("caído") }

        val data = useCase.loadHomeDataFromLocal()

        assertTrue(data.products.isEmpty())
    }

    @Test
    fun loadHomeData_reparte_los_productos_por_tipo() = runTest {
        database.products += menu

        val data = useCase.loadHomeDataFromLocal()

        assertEquals(listOf(pizza), data.pizzaProducts)
        assertEquals(listOf(extra, bebida), data.extraProducts)
        assertEquals(listOf(promo), data.promotionsProducts)
        assertEquals(listOf(envio), data.deliveryProducts)
    }

    @Test
    fun loadHomeData_usa_la_primera_sucursal_por_defecto() = runTest {
        database.products += menu
        network.onGetBranches = { listOf(branch("3"), branch("4")) }

        val data = useCase.loadHomeDataFromLocal()

        assertEquals(listOf(branch("3"), branch("4")), data.branches)
        assertEquals("3", data.defaultBranchId)
    }

    @Test
    fun loadHomeData_sin_sucursales_usa_la_1() = runTest {
        database.products += menu
        network.onGetBranches = { emptyList() }

        val data = useCase.loadHomeDataFromLocal()

        assertTrue(data.branches.isEmpty())
        assertEquals("1", data.defaultBranchId)
    }

    @Test
    fun loadHomeData_si_fallan_las_sucursales_sigue_con_la_1() = runTest {
        database.products += menu
        network.onGetBranches = { throw RuntimeException("caído") }

        val data = useCase.loadHomeDataFromLocal()

        assertTrue(data.branches.isEmpty())
        assertEquals("1", data.defaultBranchId)
        assertEquals(menu, data.products)
    }

    @Test
    fun loadHomeData_guarda_las_sucursales_en_cache() = runTest {
        database.products += menu
        network.onGetBranches = { listOf(branch("3")) }

        useCase.loadHomeDataFromLocal()
        val second = useCase.loadHomeDataFromLocal()

        assertEquals(listOf(branch("3")), second.branches)
        assertEquals(1, callsTo("getBranches"))
    }

    @Test
    fun loadHomeData_no_guarda_en_cache_una_lista_vacia() = runTest {
        database.products += menu
        network.onGetBranches = { emptyList() }

        useCase.loadHomeDataFromLocal()
        useCase.loadHomeDataFromLocal()

        assertEquals(2, callsTo("getBranches"))
    }

    // endregion

    // region getBranch

    @Test
    fun getBranch_pide_siempre_al_servidor_y_actualiza_la_cache() = runTest {
        database.products += menu
        network.onGetBranches = { listOf(branch("3")) }

        assertEquals(listOf(branch("3")), useCase.getBranch())
        useCase.loadHomeDataFromLocal()

        // loadHomeData usó la caché que dejó getBranch.
        assertEquals(1, callsTo("getBranches"))
    }

    // endregion

    // region Sesión

    @Test
    fun checkSession_sin_usuario_devuelve_null() = runTest {
        assertNull(useCase.checkSessionAndRefreshToken())
    }

    @Test
    fun checkSession_sin_token_devuelve_null() = runTest {
        database.user = user(token = "")

        assertNull(useCase.checkSessionAndRefreshToken())
    }

    @Test
    fun checkSession_con_token_devuelve_el_usuario_sin_refrescar() = runTest {
        val local = user(token = "access")
        database.user = local

        assertEquals(local, useCase.checkSessionAndRefreshToken())
        assertEquals(0, callsTo("refreshToken"))
    }

    @Test
    fun saveUserLocal_y_getUserLocal_usan_la_base_local() = runTest {
        useCase.saveUserLocal(user())

        assertEquals(user(), useCase.getUserLocal())
    }

    @Test
    fun logout_borra_el_usuario_local() = runTest {
        database.user = user()

        useCase.logout()

        assertNull(database.user)
        assertEquals(1, database.logoutCalls)
    }

    @Test
    fun deleteUser_elimina_en_el_servidor_y_borra_el_usuario_local() = runTest {
        database.user = user()
        var deletedId: String? = null
        network.onDeleteUser = { deletedId = it; "eliminado" }

        val result = useCase.deleteUser("u1")

        assertEquals("eliminado", result)
        assertEquals("u1", deletedId)
        assertNull(database.user)
    }

    @Test
    fun deleteUser_si_el_servidor_falla_conserva_el_usuario_local() = runTest {
        database.user = user()
        network.onDeleteUser = { throw RuntimeException("caído") }

        assertFailsWith<RuntimeException> { useCase.deleteUser("u1") }
        assertEquals(user(), database.user)
    }

    // endregion

    // region Métodos que solo delegan en la red

    @Test
    fun login_delega_en_la_red() = runTest {
        val response = LoginResponse(accessToken = "access")
        var sent: LoginRequest? = null
        network.onLogin = { sent = it; response }

        val result = useCase.login(LoginRequest("ana", "secreto"))

        assertSame(response, result)
        assertEquals(LoginRequest("ana", "secreto"), sent)
    }

    @Test
    fun confirmOrderMobile_usa_confirmado_y_pagado_por_defecto() = runTest {
        var sent: ConfirmOrderRequest? = null
        network.onConfirmOrderMobile = { _, request -> sent = request; CreateOrderMobileResponse(ok = true) }

        useCase.confirmOrderMobile("G1")

        assertEquals(ConfirmOrderRequest(state = "CONFIRMADO", statePay = "PAGADO"), sent)
    }

    @Test
    fun los_demas_metodos_llaman_al_mismo_metodo_de_la_red() = runTest {
        network.onCalculatePriceDelivery = { branch, lat, lng -> "$branch|$lat|$lng" }
        network.onCreatePaymentSession = { amount, email, orderId -> "$amount|$email|$orderId" }
        network.onDeleteGeneralOrder = { "borrado $it" }

        assertEquals("2|-12|-77", useCase.calculatePriceDelivery("2", "-12", "-77"))
        assertEquals("300.5|ana@correo.com|G1", useCase.createPaymentSession(300.5, "ana@correo.com", "G1"))
        assertEquals("borrado G1", useCase.deleteGeneralOrder("G1"))
        assertTrue(useCase.loadParentOrder("u1").isEmpty())

        assertEquals(
            listOf("calculatePriceDelivery", "createPaymentSession", "deleteGeneralOrder", "loadParentOrder"),
            network.calls,
        )
    }

    // endregion
}
