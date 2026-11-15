package com.example.devicersapp.data.datasource

import com.example.devicersapp.ui.models.*

/**
 * Operaciones de seguimiento y solicitudes para cuentas privadas.
 */
interface FollowRemoteDataSource {

    /**
     * Crea o elimina un seguimiento aprobado.
     * Se conserva para las relaciones existentes.
     */
    suspend fun setFollowing(
        followerId: Int,
        followedId: Int,
        following: Boolean
    ): FollowStatus

    suspend fun getFollowers(userId: Int): List<FollowInfo>

    suspend fun getFollowing(userId: Int): List<FollowInfo>

    /**
     * Obtiene la relación real entre dos usuarios:
     * no seguido, solicitud pendiente o siguiendo.
     */
    suspend fun getRelationshipState(
        followerId: Int,
        followedId: Int
    ): FollowRelationshipState

    /**
     * Envía una solicitud a una cuenta privada.
     * No incrementa los contadores de seguidores.
     */
    suspend fun sendFollowRequest(
        requesterId: Int,
        targetId: Int
    ): FollowStatus

    /**
     * Cancela una solicitud enviada.
     */
    suspend fun cancelFollowRequest(
        requesterId: Int,
        targetId: Int
    ): FollowStatus

    /**
     * Obtiene solicitudes pendientes recibidas.
     */
    suspend fun getPendingFollowRequests(
        targetId: Int
    ): List<FollowRequestInfo>

    /**
     * Acepta o rechaza una solicitud.
     * La aceptación crea el seguimiento aprobado.
     */
    suspend fun respondToFollowRequest(
        targetId: Int,
        requesterId: Int,
        accept: Boolean
    ): FollowStatus
}
