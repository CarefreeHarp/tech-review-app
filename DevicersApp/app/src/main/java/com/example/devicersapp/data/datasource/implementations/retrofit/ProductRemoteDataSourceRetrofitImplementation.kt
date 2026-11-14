package com.example.devicersapp.data.datasource.implementations.retrofit

import com.example.devicersapp.data.datasource.*
import com.example.devicersapp.data.datasource.services.*
import com.example.devicersapp.data.dto.ResponseDTO.retrofit.*
import com.example.devicersapp.data.dto.ResponseDTO.shared.*
import com.example.devicersapp.data.dto.RequestDTO.retrofit.*
import com.example.devicersapp.ui.models.*
import javax.inject.Inject

import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.tasks.await

/** Implementa artículos con Express y convierte sus respuestas a los modelos comunes. */
class ProductRemoteDataSourceRetrofitImplementation @Inject constructor(
    private val service: ProductRetrofitService
) : ProductRemoteDataSource {
    override suspend fun getProducts(): List<ProductInfo> = service.getProducts().map {
        it.toProductInfo().copy(
            reviews = emptyList(),
            stores = emptyList()
        )
    }

    /** Express no notifica cambios: el flujo emite una sola lectura del catálogo y termina. */
    override fun listenProducts(): Flow<List<ProductInfo>> = flow { emit(getProducts()) }
    override suspend fun getProductById(productId: Int): ProductInfo =
        service.getProductById(productId).toProductInfo().copy(reviews = emptyList())

    override suspend fun getStores(productId: Int): List<ArticleStoreInfo> = getProductById(productId).stores

    /** Express todavía no expone endpoints para escribir artículos, así que la administración requiere Firestore. */
    override suspend fun createProduct(
        draft: ProductDraft,
        approvedRequestId: String?
    ): ProductInfo = throw UnsupportedOperationException(ADMIN_UNAVAILABLE)

    /** Express todavía no expone endpoints para escribir artículos. */
    override suspend fun updateProduct(
        productId: Int,
        draft: ProductDraft
    ): ProductInfo = throw UnsupportedOperationException(ADMIN_UNAVAILABLE)

    /** Express todavía no expone endpoints para escribir artículos. */
    override suspend fun setProductActive(
        productId: Int,
        isActive: Boolean
    ): Unit = throw UnsupportedOperationException(ADMIN_UNAVAILABLE)

    private companion object {
        const val ADMIN_UNAVAILABLE = "La administración de productos solo está disponible con Firestore."
    }
}
