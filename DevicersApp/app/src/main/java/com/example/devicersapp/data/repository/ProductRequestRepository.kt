package com.example.devicersapp.data.repository

import com.example.devicersapp.data.datasource.*
import com.example.devicersapp.ui.models.*

/** Consulta y crea solicitudes con los campos exactos del esquema común. */
class ProductRequestRepository(private val source: ProductRequestRemoteDataSource) {
    suspend fun getRequests(userId: Int): List<ProductRequestInfo> = source.getRequests(userId)
    suspend fun submit(
        id: String,
        userId: Int,
        suggestion: ProductSuggestion
    ): ProductRequestInfo {
        require(suggestion.productName.isNotBlank())
        return source.submit(
            id,
            userId,
            suggestion
        )
    }

    /** Solicitudes pendientes, de la más antigua a la más reciente, para atenderlas en orden de llegada. */
    suspend fun getPendingRequests(): Result<List<ProductRequestInfo>> =
        repositoryResult { source.getPendingRequests().sortedBy { it.createdAt } }

    suspend fun getRequestById(requestId: String): Result<ProductRequestInfo> =
        repositoryResult { source.getRequestById(requestId) }

    /** Rechaza una solicitud pendiente; aprobarla se hace al crear el producto, en la misma transacción. */
    suspend fun rejectRequest(requestId: String): Result<Unit> =
        repositoryResult { source.updateStatus(requestId, ProductRequestStatus.REJECTED) }
}
