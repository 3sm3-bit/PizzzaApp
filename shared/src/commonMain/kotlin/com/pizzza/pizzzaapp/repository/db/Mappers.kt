package com.pizzza.pizzzaapp.repository.db

import com.pizzza.pizzzaapp.model.ProductModel
import com.pizzza.pizzzaapp.repository.db.entity.ProductEntity

fun ProductEntity.toModel() = ProductModel(
    uid = uid,
    nameProduct = nameProduct,
    type = type,
    price = price,
    tamanio = tamanio,
    description = description,
    priceChosse = priceChosse,
    currency = currency,
    currencySymbol = currencySymbol,
    state = state,
    urlImg = urlImg,
    coverageLimitKm = coverageLimitKm,
    deliveryPricePerKm = deliveryPricePerKm,
    minimumDeliveryPrice = minimumDeliveryPrice,
    idProductPoster = idProductPoster
)

fun ProductModel.toEntity() = ProductEntity(
    uid = uid,
    nameProduct = nameProduct,
    type = type,
    price = price,
    tamanio = tamanio,
    description = description,
    priceChosse = priceChosse,
    currency = currency,
    currencySymbol = currencySymbol,
    state = state,
    urlImg = urlImg,
    coverageLimitKm = coverageLimitKm,
    deliveryPricePerKm = deliveryPricePerKm,
    minimumDeliveryPrice = minimumDeliveryPrice,
    idProductPoster = idProductPoster
)

fun List<ProductEntity>.toProductModelList() = map { it.toModel() }
fun List<ProductModel>.toProductEntityList() = map { it.toEntity() }
