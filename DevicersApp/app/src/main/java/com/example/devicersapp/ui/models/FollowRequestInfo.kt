package com.example.devicersapp.ui.models

/**
 * Solicitud de seguimiento enviada a una cuenta privada.
 *
 * createdAt se conserva como String para mantener el estilo de los modelos actuales.
 */
data class FollowRequestInfo(
    val requesterId: Int,
    val targetId: Int,
    val createdAt: String?
)
