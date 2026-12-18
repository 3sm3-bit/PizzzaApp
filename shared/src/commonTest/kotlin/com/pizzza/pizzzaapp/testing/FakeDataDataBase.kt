package com.pizzza.pizzzaapp.testing

// Copia del fake de :core:testing para commonTest (aquí corre también en iOS;
// :core:testing es solo Android). Si cambias uno, cambia el otro.

import com.pizzza.pizzzaapp.model.ProductModel
import com.pizzza.pizzzaapp.model.UserModel
import com.pizzza.pizzzaapp.usecases.network.IDataDataBase

/** Base de datos local en memoria para tests (sustituye a Room). */
class FakeDataDataBase(
    var user: UserModel? = null,
    products: List<ProductModel> = emptyList(),
) : IDataDataBase {

    val products: MutableList<ProductModel> = products.toMutableList()
    var logoutCalls = 0
        private set

    override suspend fun getProducts(): List<ProductModel> = products.toList()
    override suspend fun deleteAll() = products.clear()
    override suspend fun insertAll(list: List<ProductModel>) { products.addAll(list) }
    override suspend fun saveUserLocal(user: UserModel) { this.user = user }
    override suspend fun getUserLocal(): UserModel? = user
    override suspend fun logout() {
        logoutCalls++
        user = null
    }
}
