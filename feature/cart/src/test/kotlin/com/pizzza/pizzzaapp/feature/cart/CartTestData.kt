package com.pizzza.pizzzaapp.feature.cart

import com.pizzza.pizzzaapp.core.ui.model.OrderItem
import com.pizzza.pizzzaapp.model.ProductModel
import com.pizzza.pizzzaapp.model.UserModel

/** Datos de prueba compartidos por los tests de CartViewModel. */
object CartTestData {

    /** ID fijo que devuelve `newId()` en los tests. */
    const val FIXED_ID = "abcd-1234-efgh-5678-ijkl"

    /** Lo que queda de [FIXED_ID] tras quitar guiones y tomar 16 caracteres. */
    const val FIXED_ITEM_UID = "abcd1234efgh5678"

    fun product(
        uid: String = "p1",
        price: String = "100",
        priceChosse: String = "20",
        type: String = "1",
    ) = ProductModel(
        uid = uid,
        nameProduct = "Pizza $uid",
        type = type,
        price = price,
        priceChosse = priceChosse,
        tamanio = "FAMILIAR",
        currencySymbol = "$",
        idProductPoster = "poster-$uid",
    )

    fun deliveryProduct(price: String = "40") = product(uid = "delivery", price = price, type = "5")

    fun item(
        id: String,
        product: ProductModel = product(),
        quantity: Int = 1,
        cheeseFilledCrust: Boolean = false,
        note: String = "",
    ) = OrderItem(
        id = id,
        product = product,
        quantity = quantity,
        cheeseFilledCrust = cheeseFilledCrust,
        note = note,
    )

    fun user(
        address: String = "Av. Siempre Viva 742",
        latitude: String = "-12.1",
        longitude: String = "-77.0",
    ) = UserModel(
        uid = "u1",
        nameUser = "ana",
        names = "Ana",
        lastName = "Pérez",
        document = "",
        email = "ana@correo.com",
        phone = "5512345678",
        address = address,
        rol = "CLIENTE",
        area = "",
        longitude = longitude,
        latitude = latitude,
        token = "token",
    )
}
