package com.example.devicersapp.data.datasource

import com.example.devicersapp.ui.models.*
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow

/** Operaciones de artículos; devuelve modelos comunes y propaga los errores de la fuente seleccionada. */
interface ProductRemoteDataSource {
    suspend fun getProducts(): List<ProductInfo>

    /** Consulta hasta diez productos anteriores al ID indicado, de mayor a menor. */
    suspend fun getProductsPage(beforeId: Int?): List<ProductInfo> = getProducts()
        .asSequence()
        .filter { beforeId == null || it.id < beforeId }
        .sortedByDescending { it.id }
        .take(10)
        .toList()

    /** Observa la página más reciente, como el listener de mensajes recientes del chat. */
    fun listenRecentProducts(): Flow<List<ProductInfo>> = flow {
        emit(getProductsPage(null))
    }

    /** Catálogo en vivo: a diferencia de [getProducts], emite una lista nueva cada vez que cambian los artículos. */
    fun listenProducts(): Flow<List<ProductInfo>>
    suspend fun getProductById(productId: Int): ProductInfo
    suspend fun getStores(productId: Int): List<ArticleStoreInfo>

    /**
     * Crea un producto del catálogo con el siguiente ID numérico disponible.
     *
     * @param approvedRequestId Solicitud que originó el producto; si se indica, se marca como aprobada
     * en la misma operación, de modo que no puedan quedar el producto y la solicitud en estados distintos.
     */
    suspend fun createProduct(
        draft: ProductDraft,
        approvedRequestId: String? = null
    ): ProductInfo

    /** Reemplaza los campos editables de un producto existente y devuelve su versión actualizada. */
    suspend fun updateProduct(
        productId: Int,
        draft: ProductDraft
    ): ProductInfo

    /** Borrado lógico: un producto inactivo deja de mostrarse en el catálogo, pero conserva sus reseñas. */
    suspend fun setProductActive(
        productId: Int,
        isActive: Boolean
    )
}
