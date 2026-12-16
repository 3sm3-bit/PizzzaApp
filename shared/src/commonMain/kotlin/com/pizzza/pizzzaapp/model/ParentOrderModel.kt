package com.pizzza.pizzzaapp.model

data class ParentOrderModel(
    val uid: String,
    val nameClient: String,
    val description: String,
    val price: String,
    val phone: String,
    val date: String,
    val state: String,
    val address: String,
    val reception: String,
    val symbol: String,
    val branchId: String,
    val stage: String,
    val latitude: String,
    val longitude: String,
    val currentLatitude: String,
    val currentLongitude: String,
    val statePay: String,
    val userId: String,
    val driverId: String,
    val orders: List<OrderModel>
)
