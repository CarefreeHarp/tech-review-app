package com.example.devicersapp.data.repository

import com.example.devicersapp.data.datasource.*
import com.example.devicersapp.ui.models.*

import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

/** Consulta el catálogo y las tiendas de artículos; no mezcla implementaciones ni datos de muestra. */
class ProductRepository(private val source: ProductRemoteDataSource) {
    /** Entrega una página del catálogo, manteniendo el cursor sobre los documentos originales. */
    suspend fun getProductsPage(beforeId: Int?): List<ProductInfo> = source.getProductsPage(beforeId)

    /** Escucha solo los productos más recientes para detectar novedades del catálogo. */
    fun listenRecentProducts(): Flow<List<ProductInfo>> = source.listenRecentProducts()

    suspend fun getProducts(includeInactive: Boolean = false): Result<List<ProductInfo>> = repositoryResult {
        source.getProducts().filter { includeInactive || it.isActive }
    }

    /**
     * Catálogo en vivo: cada emisión de la fuente llega filtrada igual que en [getProducts]. Los errores
     * no se envuelven en Result; detienen el flujo y el ViewModel los maneja con catch.
     */
    fun getProductsLive(includeInactive: Boolean = false): Flow<List<ProductInfo>> =
        source.listenProducts().map { products -> products.filter { includeInactive || it.isActive } }

    suspend fun getProductById(productId: Int): Result<ProductInfo> =
        repositoryResult { source.getProductById(productId) }

    suspend fun getStores(productId: Int): List<ArticleStoreInfo> = source.getStores(productId)
}
