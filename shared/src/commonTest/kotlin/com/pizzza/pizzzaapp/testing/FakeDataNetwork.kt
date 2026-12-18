package com.pizzza.pizzzaapp.testing

// Copia del fake de :core:testing para commonTest (aquí corre también en iOS;
// :core:testing es solo Android). Si cambias uno, cambia el otro.

import com.pizzza.pizzzaapp.model.BranchModel
import com.pizzza.pizzzaapp.model.ParentOrderModel
import com.pizzza.pizzzaapp.model.ProductModel
import com.pizzza.pizzzaapp.repository.network.model.ConfirmOrderRequest
import com.pizzza.pizzzaapp.repository.network.model.CreateOrderMobileResponse
import com.pizzza.pizzzaapp.repository.network.model.LoginRequest
import com.pizzza.pizzzaapp.repository.network.model.LoginResponse
import com.pizzza.pizzzaapp.repository.network.model.OrderResponse
import com.pizzza.pizzzaapp.repository.network.model.RefreshTokenResponse
import com.pizzza.pizzzaapp.repository.network.model.UserResponse
import com.pizzza.pizzzaapp.usecases.network.IDataNetwork

/**
 * Red falsa para tests. Cada llamada se responde con la lambda `on…`
 * correspondiente; las que no configures fallan con un mensaje claro.
 * Las llamadas quedan registradas en [calls] para comprobar qué se pidió.
 *
 * ```
 * val network = FakeDataNetwork().apply {
 *     onSyncProducts = { listOf(pizza) }
 *     onLogin = { throw UnAuthorizedException() }
 * }
 * ```
 */
class FakeDataNetwork : IDataNetwork {

    /** Nombre de cada método llamado, en orden. */
    val calls = mutableListOf<String>()

    var onLoadParentOrder: suspend (userId: String) -> List<ParentOrderModel> = { emptyList() }
    var onGetOrderById: suspend (orderId: String) -> ParentOrderModel = { notConfigured("getOrderById") }
    var onDeleteGeneralOrder: suspend (orderId: String) -> String = { "" }
    var onSyncProducts: suspend () -> List<ProductModel> = { emptyList() }
    var onCreateOrder: suspend (List<OrderResponse>) -> String = { "" }
    var onCreateOrderMobile: suspend (List<OrderResponse>) -> CreateOrderMobileResponse = { notConfigured("createOrderMobile") }
    var onConfirmOrderMobile: suspend (String, ConfirmOrderRequest) -> CreateOrderMobileResponse = { _, _ -> notConfigured("confirmOrderMobile") }
    var onCalculatePriceDelivery: suspend (branchId: String, lat: String, lng: String) -> String = { _, _, _ -> "0" }
    var onRegisterUser: suspend (UserResponse) -> String = { "" }
    var onDeleteUser: suspend (userId: String) -> String = { "" }
    var onLogin: suspend (LoginRequest) -> LoginResponse = { notConfigured("login") }
    var onRefreshToken: suspend (String) -> RefreshTokenResponse = { notConfigured("refreshToken") }
    var onCreatePaymentSession: suspend (amount: Double, email: String, orderId: String) -> String = { _, _, _ -> "" }
    var onGetBranches: suspend () -> List<BranchModel> = { emptyList() }

    override suspend fun loadParentOrder(userId: String) = record("loadParentOrder") { onLoadParentOrder(userId) }
    override suspend fun getOrderById(orderId: String) = record("getOrderById") { onGetOrderById(orderId) }
    override suspend fun deleteGeneralOrder(orderId: String) = record("deleteGeneralOrder") { onDeleteGeneralOrder(orderId) }
    override suspend fun syncProducts() = record("syncProducts") { onSyncProducts() }
    override suspend fun createOrder(data: List<OrderResponse>) = record("createOrder") { onCreateOrder(data) }
    override suspend fun createOrderMobile(data: List<OrderResponse>) = record("createOrderMobile") { onCreateOrderMobile(data) }
    override suspend fun confirmOrderMobile(ordenGeneralUid: String, request: ConfirmOrderRequest) =
        record("confirmOrderMobile") { onConfirmOrderMobile(ordenGeneralUid, request) }
    override suspend fun calculatePriceDelivery(branchId: String, latitude: String, longitude: String) =
        record("calculatePriceDelivery") { onCalculatePriceDelivery(branchId, latitude, longitude) }
    override suspend fun registerUser(data: UserResponse) = record("registerUser") { onRegisterUser(data) }
    override suspend fun deleteUser(userId: String) = record("deleteUser") { onDeleteUser(userId) }
    override suspend fun login(data: LoginRequest) = record("login") { onLogin(data) }
    override suspend fun refreshToken(refreshToken: String) = record("refreshToken") { onRefreshToken(refreshToken) }
    override suspend fun createPaymentSession(amount: Double, email: String, orderId: String) =
        record("createPaymentSession") { onCreatePaymentSession(amount, email, orderId) }
    override suspend fun getBranches() = record("getBranches") { onGetBranches() }

    private suspend fun <T> record(name: String, block: suspend () -> T): T {
        calls += name
        return block()
    }

    private fun notConfigured(name: String): Nothing =
        error("FakeDataNetwork.$name no está configurado: asigna on${name.replaceFirstChar { it.uppercase() }} en el test")
}
