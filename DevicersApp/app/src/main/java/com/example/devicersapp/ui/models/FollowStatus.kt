package com.example.devicersapp.ui.models

/** Estado confirmado de la relación y cantidad de seguidores del perfil de destino. */
data class FollowStatus(
    val isFollowing: Boolean,
    val followersCount: Int
)
