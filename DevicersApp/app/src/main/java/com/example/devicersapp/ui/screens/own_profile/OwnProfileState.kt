package com.example.devicersapp.ui.screens.own_profile

import androidx.annotation.StringRes
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.devicersapp.ui.utils.adaptive.AppWindowSize

import com.example.devicersapp.ui.models.SuperlikePackage
import com.example.devicersapp.ui.models.ProfileContent
import com.example.devicersapp.ui.models.ReviewContent
import com.example.devicersapp.ui.models.UserReliabilityInfo

/** Representa el estado visible de la pantalla del perfil propio. */
data class OwnProfileState(
    val windowSize: AppWindowSize = AppWindowSize.Compact,
    val contentWidthFraction: Float = 1f,
    val editButtonHorizontalPadding: Dp = 0.dp,
    val reviewColumnCount: Int = 2,
    val userId: String? = null,
    val displayName: String = "",
    val email: String = "",
    val profile: ProfileContent? = null,
    val profileImageUrl: String? = null,
    val reviews: List<ReviewContent> = emptyList(),
    val reviewSearchText: String = "",
    val filteredReviews: List<ReviewContent> = emptyList(),
    val loadingMore: Boolean = false,
    val hasMoreReviews: Boolean = false,
    @param:StringRes val loadMoreError: Int? = null,
    val loading: Boolean = false,
    // Recarga pedida al deslizar: el perfil actual sigue visible hasta que llega el nuevo.
    val refreshing: Boolean = false,
    val deleting: Boolean = false,
    @param:StringRes val errorMessageResId: Int? = null,
    val isEmailVerified: Boolean = false,
    val verificationEmailSending: Boolean = false,
    @param:StringRes val verificationMessageResId: Int? = null,
    val verificationErrorMessage: String? = null,
    val reliabilityExpanded: Boolean = false,
    val reliability: UserReliabilityInfo? = null,
    // Muestra el acceso al panel de administración en las opciones del perfil.
    val isAdmin: Boolean = false,
    val superlikeShopVisible: Boolean = false,
    val superlikePackages: List<SuperlikePackage> = emptyList(),
    val superlikeBalance: Int = 0,
    val superlikeLoading: Boolean = false,
    val superlikeError: Boolean = false,
    val superlikePaymentStatus: String? = null,
    val superlikeCheckoutUrl: String? = null
)
