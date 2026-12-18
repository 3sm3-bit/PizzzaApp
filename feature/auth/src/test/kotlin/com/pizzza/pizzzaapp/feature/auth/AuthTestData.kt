package com.pizzza.pizzzaapp.feature.auth

import com.pizzza.pizzzaapp.model.ParentOrderModel
import com.pizzza.pizzzaapp.model.UserModel
import com.pizzza.pizzzaapp.repository.network.model.LoginResponse
import com.pizzza.pizzzaapp.repository.network.model.UserResponse

/** Datos de prueba compartidos por los tests de AuthViewModel. */
object AuthTestData {

    fun userResponse(rol: String? = "CLIENTE") = UserResponse(
        uid = "u1",
        nameUser = "ana",
        names = "Ana",
        lastName = "Pérez",
        email = "ana@correo.com",
        phone = "5512345678",
        address = "Calle 1",
        rol = rol,
        latitude = "-12",
        longitude = "-77",
    )

    fun loginResponse(rol: String? = "CLIENTE") = LoginResponse(
        user = userResponse(rol),
        accessToken = "access",
        refreshToken = "refresh",
    )

    fun user(uid: String = "u1", rol: String = "CLIENTE") = UserModel(
        uid = uid,
        nameUser = "ana",
        names = "Ana",
        lastName = "Pérez",
        document = "",
        email = "ana@correo.com",
        phone = "5512345678",
        address = "Calle 1",
        rol = rol,
        area = "1",
        longitude = "-77",
        latitude = "-12",
        token = "access",
    )

    /** ParentOrderModel no tiene valores por defecto: este arma uno mínimo. */
    fun parentOrder(uid: String = "G1", state: String = "PENDIENTE") = ParentOrderModel(
        uid = uid, nameClient = "Ana", description = "", price = "100", phone = "", date = "",
        state = state, address = "", reception = "DELIVERY", symbol = "$", branchId = "1", stage = "1",
        latitude = "0", longitude = "0", currentLatitude = "0", currentLongitude = "0",
        statePay = "PENDIENTE", userId = "u1", driverId = "0", orders = emptyList(),
    )
}
