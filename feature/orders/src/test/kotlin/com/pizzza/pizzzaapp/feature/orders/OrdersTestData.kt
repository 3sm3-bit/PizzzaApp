package com.pizzza.pizzzaapp.feature.orders

import com.pizzza.pizzzaapp.model.BranchModel
import com.pizzza.pizzzaapp.model.HomeDataModel
import com.pizzza.pizzzaapp.model.ParentOrderModel
import com.pizzza.pizzzaapp.model.ProductModel
import com.pizzza.pizzzaapp.model.UserModel

/** Datos de prueba compartidos por los tests de pedidos. */
object OrdersTestData {

    fun product(uid: String = "p1", type: String = "1") =
        ProductModel(uid = uid, nameProduct = "Producto $uid", type = type, price = "100")

    fun branch(identifier: String) = BranchModel(
        nameBranch = "Sucursal $identifier", identifier = identifier, description = "",
        address = "", phone = "", latitude = "0", longitude = "0", uid = identifier,
    )

    fun homeData(
        products: List<ProductModel> = listOf(product("p1", "1"), product("p5", "5")),
        branches: List<BranchModel> = listOf(branch("3")),
    ) = HomeDataModel(
        products = products,
        pizzaProducts = products.filter { it.type == "1" },
        extraProducts = products.filter { it.type == "2" || it.type == "3" },
        promotionsProducts = products.filter { it.type == "4" },
        deliveryProducts = products.filter { it.type == "5" },
        branches = branches,
        defaultBranchId = branches.firstOrNull()?.identifier ?: "1",
    )

    /** ParentOrderModel no tiene valores por defecto: este arma uno mínimo. */
    fun parentOrder(uid: String, state: String = "PENDIENTE") = ParentOrderModel(
        uid = uid, nameClient = "Ana", description = "", price = "100", phone = "", date = "",
        state = state, address = "", reception = "DELIVERY", symbol = "$", branchId = "1", stage = "1",
        latitude = "0", longitude = "0", currentLatitude = "0", currentLongitude = "0",
        statePay = "PENDIENTE", userId = "u1", driverId = "0", orders = emptyList(),
    )

    fun user(uid: String = "u1") = UserModel(
        uid = uid, nameUser = "ana", names = "Ana", lastName = "Pérez", document = "",
        email = "ana@correo.com", phone = "", address = "", rol = "CLIENTE", area = "1",
        longitude = "", latitude = "", token = "access",
    )
}
