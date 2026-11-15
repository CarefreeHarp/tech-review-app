package com.example.devicersapp.ui.models

/**
 * Resultado confirmado de una operación de seguimiento.
 *
 * Los seguidores pendientes no se incluyen en followersCount.
 */
data class FollowStatus(
    val isFollowing: Boolean,
    val followersCount: Int,
    val relationshipState: FollowRelationshipState =
        if (isFollowing) {
            FollowRelationshipState.FOLLOWING
        } else {
            FollowRelationshipState.NOT_FOLLOWING
        }
)
