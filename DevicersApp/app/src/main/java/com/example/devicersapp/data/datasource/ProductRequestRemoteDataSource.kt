package com.example.devicersapp.data.datasource

import com.example.devicersapp.ui.models.*

/** Operaciones de solicitudes de productos; devuelve modelos comunes y propaga los errores de la fuente seleccionada. */
interface ProductRequestRemoteDataSource {
    suspend fun getRequests(userId: Int): List<ProductRequestInfo>
    suspend fun submit(
        requestId: String,
        userId: Int,
        suggestion: ProductSuggestion
    ): ProductRequestInfo

    /** Solicitudes que todavía no han sido aprobadas ni rechazadas, de cualquier usuario. */
    suspend fun getPendingRequests(): List<ProductRequestInfo>

    /** Obtiene una solicitud por su identificador textual. */
    suspend fun getRequestById(requestId: String): ProductRequestInfo

    /** Resuelve una solicitud pendiente como aprobada o rechazada; una ya resuelta no se puede cambiar. */
    suspend fun updateStatus(
        requestId: String,
        status: String
    )
}
