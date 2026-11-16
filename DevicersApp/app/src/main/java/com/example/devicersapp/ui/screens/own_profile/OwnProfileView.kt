package com.example.devicersapp.ui.screens.own_profile

import com.example.devicersapp.ui.utils.profile.ReliabilityMeter
import com.example.devicersapp.ui.screens.own_profile.components.EmailVerificationNotice
import com.example.devicersapp.ui.screens.own_profile.components.OwnProfileSkeleton
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.itemsIndexed
import androidx.lifecycle.compose.LifecycleEventEffect
import androidx.lifecycle.Lifecycle
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import com.example.devicersapp.ui.utils.profile.ProfileLoadStatus
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import android.content.ActivityNotFoundException
import androidx.compose.ui.platform.LocalUriHandler
import com.example.devicersapp.ui.utils.superlike.SuperlikeDialog
import androidx.compose.ui.platform.LocalWindowInfo
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.example.devicersapp.R
import com.example.devicersapp.ui.theme.DevicersAppTheme
import com.example.devicersapp.ui.theme.LocalDevicersColors
import com.example.devicersapp.ui.utils.adaptive.AppWindowSize
import com.example.devicersapp.ui.utils.profile.ProfileHeader
import com.example.devicersapp.ui.utils.profile.ProfileProductCard
import com.example.devicersapp.ui.utils.scaffold.DevicersScaffold
import com.example.devicersapp.ui.utils.tabs.SectionTabsRow
import com.example.devicersapp.ui.utils.navigation.TopBarStyle
import com.example.devicersapp.ui.utils.navigation.SearchBar
import com.example.devicersapp.ui.utils.refresh.DevicersPullToRefresh

/**
 * Configura el perfil propio y observa su estado desde el ViewModel.
 */
@Composable
fun OwnProfileView(
    onReviewClick: (Int) -> Unit = {},
    onSavedReviewsClick: () -> Unit = {},
    onEditProfileClick: () -> Unit = {},
    modifier: Modifier = Modifier,
    viewModel: OwnProfileViewModel,
    onProfileClick: (String) -> Unit = {},
    onFollowersClick: (String) -> Unit = {},
    onFollowingClick: (String) -> Unit = {}
) {
    val uiState by viewModel.uiState.collectAsState()
    val windowWidth = with(LocalDensity.current) {
        LocalWindowInfo.current.containerSize.width.toDp()
    }
    LaunchedEffect(windowWidth) {
        viewModel.onWindowWidthChanged(windowWidth)
    }
    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) { viewModel.onResume() }
    val uriHandler = LocalUriHandler.current
    LaunchedEffect(uiState.superlikeCheckoutUrl) {
        uiState.superlikeCheckoutUrl?.let { url ->
            try {
                uriHandler.openUri(url)
                viewModel.clearSuperlikeCheckoutUrl()
            } catch (error: IllegalArgumentException) {
                viewModel.onSuperlikeCheckoutFailed()
            } catch (error: ActivityNotFoundException) {
                viewModel.onSuperlikeCheckoutFailed()
            }
        }
    }
    if (uiState.superlikeShopVisible) {
        SuperlikeDialog(
            balance = uiState.superlikeBalance,
            purchaseOnly = true,
            reviewCount = 0,
            packages = uiState.superlikePackages,
            alreadyGiven = false,
            paymentStatus = uiState.superlikePaymentStatus,
            inProgress = uiState.superlikeLoading,
            error = uiState.superlikeError,
            onGive = {},
            onPurchase = viewModel::purchaseSuperlikes,
            onDismiss = viewModel::closeSuperlikeShop
        )
    }


    OwnProfileViewContent(
        onProfileClick = onProfileClick,
        onFollowersClick = onFollowersClick,
        onFollowingClick = onFollowingClick,
        state = uiState,
        onReliabilityToggle = viewModel::onReliabilityToggle,
        onRetry = viewModel::loadProfile,
        onRefresh = viewModel::onRefresh,
        onResendVerificationClick = viewModel::onResendVerificationEmail,
        onSavedClick = onSavedReviewsClick,
        onEditProfileClick = onEditProfileClick,
        onReviewClick = onReviewClick,
        onReviewSearchTextChange = viewModel::onReviewSearchTextChanged,
        onLoadMoreReviews = viewModel::loadMoreReviews,
        onRetryMoreReviews = viewModel::retryMoreReviews,
        modifier = modifier
            .fillMaxSize()
            .background(LocalDevicersColors.current.background)
    )
}

/**
 * Ensambla la cabecera del perfil propio, sus secciones y la cuadrícula de reseñas.
 *
 * @param onRefresh Acción solicitada al deslizar hacia abajo sobre el perfil para recargarlo.
 */
@Composable
fun OwnProfileViewContent(
    state: OwnProfileState,
    onRefresh: () -> Unit = {},
    onReliabilityToggle: () -> Unit = {},
    onSavedClick: () -> Unit,
    onReviewClick: (Int) -> Unit,
    onReviewSearchTextChange: (String) -> Unit = {},
    onLoadMoreReviews: () -> Unit = {},
    onRetryMoreReviews: () -> Unit = {},
    onEditProfileClick: () -> Unit = {},
    onRetry: () -> Unit = {},
    onResendVerificationClick: () -> Unit = {},
    modifier: Modifier = Modifier,
    onProfileClick: (String) -> Unit = {},
    onFollowersClick: (String) -> Unit = {},
    onFollowingClick: (String) -> Unit = {}
) {
    // El margen global de grandes no se suma de nuevo al botón de edición.
    Box(
        modifier = modifier.fillMaxSize(),
        contentAlignment = Alignment.TopCenter
    ) {
        val contentModifier = Modifier
            .fillMaxHeight()
            .fillMaxWidth(state.contentWidthFraction)
        if (state.loading) {
            OwnProfileSkeleton(
                state = state,
                onSavedClick = onSavedClick,
                modifier = contentModifier
            )
            return@Box
        }
        if (state.errorMessageResId != null) {
            ProfileLoadStatus(
                state.errorMessageResId,
                onRetry,
                contentModifier
            )
            return@Box
        }
        val profile = state.profile ?: return@Box
        DevicersPullToRefresh(
            isRefreshing = state.refreshing,
            onRefresh = onRefresh,
            modifier = contentModifier
        ) {
            LazyVerticalGrid(
                // Las tarjetas se reparten el ancho disponible según la categoría de ventana.
                columns = GridCells.Fixed(state.reviewColumnCount),
                modifier = Modifier.fillMaxSize().padding(
                    horizontal = if (state.windowSize == AppWindowSize.Large) 0.dp else 20.dp
                ),
                horizontalArrangement = Arrangement.spacedBy(
                    14.dp,
                    Alignment.CenterHorizontally
                ),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                item(span = { GridItemSpan(maxLineSpan) }) {
                    Column {
                        Spacer(modifier = Modifier.height(15.dp))

                        ProfileHeader(
                            onProfileClick = onProfileClick,
                            onFollowersClick = onFollowersClick,
                            onFollowingClick = onFollowingClick,
                            profile = profile,
                            actionLabelResId = R.string.profile_edit,
                            actionHorizontalPadding = state.editButtonHorizontalPadding,
                            displayName = state.displayName,
                            email = state.email,
                            profileImageUrl = state.profileImageUrl,
                            onActionClick = onEditProfileClick,
                            showDisplayName = false
                        )
                        Spacer(modifier = Modifier.height(16.dp))
                        ReliabilityMeter(
                            reliability = state.reliability,
                            modifier = Modifier.padding(horizontal = state.editButtonHorizontalPadding),
                            isVerified = profile.isVerified,
                            isAdmin = profile.isAdmin,
                            expanded = state.reliabilityExpanded,
                            onToggle = onReliabilityToggle
                        )

                        // Solo las cuentas de correo y contraseña sin verificar ven el aviso; las sociales llegan verificadas.
                        if (!state.isEmailVerified && !state.isAdmin) {
                            Spacer(modifier = Modifier.height(16.dp))
                            EmailVerificationNotice(
                                isSending = state.verificationEmailSending,
                                modifier = Modifier.padding(horizontal = state.editButtonHorizontalPadding),
                                message = state.verificationErrorMessage
                                    ?: state.verificationMessageResId?.let { stringResource(it) },
                                isError = state.verificationErrorMessage != null,
                                onResendClick = onResendVerificationClick
                            )
                        }
                    }
                }

                item(span = { GridItemSpan(maxLineSpan) }) {
                    SectionTabsRow(
                        startLabelResId = R.string.profile_reviews,
                        endLabelResId = R.string.profile_saved,

                        // Esta pantalla siempre representa la sección de reseñas.
                        // "Guardados" navega a otro destino.
                        isStartSelected = true,

                        onStartClick = {},
                        onEndClick = onSavedClick,
                        selectedColor = LocalDevicersColors.current.primaryText
                    )
                }

                item(span = { GridItemSpan(maxLineSpan) }) {
                    SearchBar(
                        placeholder = R.string.own_profile_search_reviews,
                        text = state.reviewSearchText,
                        onTextChange = onReviewSearchTextChange,
                        placeholderStyle = MaterialTheme.typography.bodyMedium,
                        showSearchIcon = true
                    )
                }

                if (state.filteredReviews.isEmpty() && !state.loadingMore) {
                    item(span = { GridItemSpan(maxLineSpan) }) {
                        Text(
                            stringResource(
                                if (state.reviews.isEmpty()) R.string.own_profile_empty_reviews
                                else R.string.own_profile_no_matching_reviews
                            ),
                            color = LocalDevicersColors.current.textSecondary,
                            style = MaterialTheme.typography.bodyMedium
                        )
                    }
                }
                itemsIndexed(state.filteredReviews) {
                    _,
                    review ->
                    ProfileProductCard(
                        review = review,
                        onClick = {
                            onReviewClick(review.id)
                        }
                    )
                }

                if (state.hasMoreReviews || state.loadingMore || state.loadMoreError != null) {
                    item(span = { GridItemSpan(maxLineSpan) }) {
                        if (state.hasMoreReviews && !state.loadingMore && state.loadMoreError == null) {
                            LaunchedEffect(state.filteredReviews.size) { onLoadMoreReviews() }
                        }
                        Box(
                            modifier = Modifier.fillMaxWidth().padding(vertical = 16.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            if (state.loadingMore) {
                                CircularProgressIndicator(color = LocalDevicersColors.current.primaryText)
                            } else if (state.loadMoreError != null) {
                                TextButton(onClick = onRetryMoreReviews) {
                                    Text(stringResource(R.string.home_feed_retry))
                                }
                            }
                        }
                    }
                }

                item(span = { GridItemSpan(maxLineSpan) }) {
                    Spacer(modifier = Modifier.height(110.dp))
                }
            }
        }
    }
}

/** Previsualiza el contenido sin autenticar usuarios ni consultar servicios remotos. */
@Composable
@Preview(
    showBackground = true,
    heightDp = 1100
)
fun OwnProfileViewPreview() {
    val username = stringResource(R.string.username_placeholder)
    DevicersAppTheme(darkTheme = false) {
        DevicersScaffold(
            selectedItem = "profile",
            showBottomBar = true,
            topBarStyle = TopBarStyle.Profile,
            topBarUserHandle = username
        ) { padding ->
            OwnProfileViewContent(
                state = OwnProfileState(loading = true),
                onSavedClick = {},
                onReviewClick = {},
                modifier = Modifier.padding(padding)
            )
        }
    }
}

/** Previsualiza el contenido sin autenticar usuarios ni consultar servicios remotos. */
@Composable
@Preview(
    showBackground = true,
    heightDp = 1100
)
fun OwnProfileViewDarkPreview() {
    val username = stringResource(R.string.username_placeholder)
    DevicersAppTheme(darkTheme = true) {
        DevicersScaffold(
            selectedItem = "profile",
            showBottomBar = true,
            topBarStyle = TopBarStyle.Profile,
            topBarUserHandle = username
        ) { padding ->
            OwnProfileViewContent(
                state = OwnProfileState(loading = true),
                onSavedClick = {},
                onReviewClick = {},
                modifier = Modifier.padding(padding)
            )
        }
    }
}
