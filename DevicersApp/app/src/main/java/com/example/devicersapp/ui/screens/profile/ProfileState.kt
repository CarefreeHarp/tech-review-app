package com.example.devicersapp.ui.screens.profile

import com.example.devicersapp.ui.utils.adaptive.AppWindowSize
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.annotation.StringRes
import com.example.devicersapp.ui.models.ProfileContent
import com.example.devicersapp.ui.models.ReviewContent
import com.example.devicersapp.ui.models.UserReliabilityInfo
import com.example.devicersapp.ui.models.FollowRelationshipState

/** Representa los datos que necesita la vista de detalle de un perfil. */
data class ProfileState(
    val windowSize: AppWindowSize = AppWindowSize.Compact,
    val contentWidthFraction: Float = 1f,
    val reviewColumnCount: Int = 2,
    val actionHorizontalPadding: Dp = 0.dp,
    val conversationParticipantId: Int? = null,
    val profile: ProfileContent? = null,
    val reviews: List<ReviewContent> = emptyList(),
    val loadingMore: Boolean = false,
    val hasMoreReviews: Boolean = false,
    @param:StringRes val loadMoreError: Int? = null,
    val loading: Boolean = false,
    // Recarga pedida al deslizar: el perfil actual sigue visible hasta que llega el nuevo.
    val refreshing: Boolean = false,
    @param:StringRes val error: Int? = null,
    val isFollowed: Boolean = false,
    val followsYou: Boolean = false,
    val isOwnProfile: Boolean = false,
    val followInProgress: Boolean = false,
    @param:StringRes val followError: Int? = null,
    val reliabilityExpanded: Boolean = false,
    val reliability: UserReliabilityInfo? = null,
    val isPrivateAccount: Boolean = false,
    val relationshipState: FollowRelationshipState = FollowRelationshipState.NOT_FOLLOWING,
    val canViewContent: Boolean = true
)
