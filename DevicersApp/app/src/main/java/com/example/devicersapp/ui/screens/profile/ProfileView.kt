package com.example.devicersapp.ui.screens.profile

import com.example.devicersapp.ui.utils.adaptive.AppWindowSize
import androidx.compose.ui.platform.LocalWindowInfo
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.Alignment
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.Box
import androidx.compose.ui.platform.testTag
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.LaunchedEffect
import com.example.devicersapp.ui.screens.profile.components.ProfileMessageButton

import com.example.devicersapp.ui.screens.profile.components.ProfileSkeleton

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.itemsIndexed
import androidx.compose.runtime.Composable
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import androidx.compose.runtime.collectAsState
import com.example.devicersapp.ui.utils.refresh.DevicersPullToRefresh
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.example.devicersapp.R
import com.example.devicersapp.ui.theme.DevicersAppTheme
import com.example.devicersapp.ui.theme.LocalDevicersColors
import com.example.devicersapp.ui.utils.profile.ProfileHeader
import com.example.devicersapp.ui.utils.profile.ProfileProductCard
import com.example.devicersapp.ui.utils.profile.ReliabilityMeter
import com.example.devicersapp.ui.utils.scaffold.DevicersScaffold
import com.example.devicersapp.ui.utils.tabs.SectionTab
import com.example.devicersapp.ui.utils.navigation.TopBarStyle
import com.example.devicersapp.ui.models.FollowRelationshipState
import androidx.compose.foundation.layout.Row
import androidx.compose.material3.Icon
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Lock

/** Renderiza el detalle de perfil y solicita su carga cuando cambia el identificador. */
@Composable
fun ProfileView(
    profileId: String? = null,
    onReviewClick: (Int) -> Unit = {},
    modifier: Modifier = Modifier,
    viewModel: ProfileViewModel,
    onProfileClick: (String) -> Unit = {},
    onFollowersClick: (String) -> Unit = {},
    onFollowingClick: (String) -> Unit = {},
    onConversationRequested: (Int) -> Unit = {}
) {
    val uiState by viewModel.uiState.collectAsState()
    val windowWidth = with(LocalDensity.current) {
        LocalWindowInfo.current.containerSize.width.toDp()
    }
    LaunchedEffect(windowWidth) {
        viewModel.onWindowWidthChanged(windowWidth)
    }
    LaunchedEffect(uiState.conversationParticipantId) {
        uiState.conversationParticipantId?.let { participantId ->
            viewModel.consumeConversationRequest()
            onConversationRequested(participantId)
        }
    }

    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) {
        viewModel.loadProfile(profileId)
    }

    ProfileViewContent(
        onProfileClick = onProfileClick,
        onFollowersClick = onFollowersClick,
        onFollowingClick = onFollowingClick,
        state = uiState,
        onReliabilityToggle = viewModel::onReliabilityToggle,
        onRetry = { viewModel.loadProfile(profileId) },
        onFollowClick = viewModel::onFollowClick,
        onMessageClick = viewModel::onMessageClick,
        onReviewClick = onReviewClick,
        onLoadMoreReviews = viewModel::loadMoreReviews,
        onRefresh = viewModel::onRefresh,
        modifier = modifier
            .fillMaxSize()
            .background(LocalDevicersColors.current.background)
    )
}

/**
 * Ensambla la cabecera del perfil y la cuadrícula de productos que ya calificó.
 *
 * @param onRefresh Acción solicitada al deslizar hacia abajo sobre el perfil para recargarlo.
 */
@Composable
fun ProfileViewContent(
    state: ProfileState,
    onRefresh: () -> Unit = {},
    onReliabilityToggle: () -> Unit = {},
    onFollowClick: () -> Unit,
    onMessageClick: () -> Unit = {},
    onReviewClick: (Int) -> Unit,
    onLoadMoreReviews: () -> Unit = {},
    onRetry: () -> Unit = {},
    modifier: Modifier = Modifier,
    onProfileClick: (String) -> Unit = {},
    onFollowersClick: (String) -> Unit = {},
    onFollowingClick: (String) -> Unit = {}
) {
    // Centra el contenido dentro de los márgenes definidos por el estado de pantalla.
    Box(
        modifier = modifier.fillMaxSize(),
        contentAlignment = Alignment.TopCenter
    ) {
        val contentModifier = Modifier
            .fillMaxHeight()
            .fillMaxWidth(state.contentWidthFraction)
        if (state.loading) {
            ProfileSkeleton(
                modifier = contentModifier,
                state = state
            )
            return@Box
        }
        state.error?.let { error ->
            Column(contentModifier.padding(20.dp)) {
                Text(
                    stringResource(error),
                    color = LocalDevicersColors.current.textPrimary
                )
                TextButton(onClick = onRetry) {
                    Text(
                        stringResource(R.string.home_feed_retry),
                        color = LocalDevicersColors.current.primaryText
                    )
                }
            }
            return@Box
        }
        val profile = state.profile ?: return@Box
        DevicersPullToRefresh(
            isRefreshing = state.refreshing,
            onRefresh = onRefresh,
            modifier = contentModifier
        ) {
            LazyVerticalGrid(
                columns = GridCells.Fixed(state.reviewColumnCount),
                modifier = Modifier.fillMaxSize().testTag("profile_screen").padding(horizontal = if (state.windowSize == AppWindowSize.Large) 0.dp else 20.dp),
                horizontalArrangement = Arrangement.spacedBy(14.dp),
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

                            actionLabelResId = when (
                                state.relationshipState
                            ) {
                                FollowRelationshipState.FOLLOWING ->
                                    R.string.activity_following

                                FollowRelationshipState.REQUESTED ->
                                    R.string.profile_follow_requested

                                FollowRelationshipState.NOT_FOLLOWING ->
                                    if (state.followsYou) {
                                        R.string.profile_follow_back
                                    } else {
                                        R.string.profile_follow
                                    }
                            },
                            actionEnabled = !state.followInProgress,
                            actionHorizontalPadding = state.actionHorizontalPadding,
                            actionIsSecondary =
                                state.relationshipState !=
                                        FollowRelationshipState.NOT_FOLLOWING,

                            onActionClick = onFollowClick,
                            additionalAction = {
                                if (!state.isOwnProfile) ProfileMessageButton(
                                    enabled = true,
                                    onClick = onMessageClick
                                )
                            }
                        )
                        Spacer(modifier = Modifier.height(16.dp))
                        ReliabilityMeter(
                            reliability = state.reliability,
                            modifier = Modifier.padding(horizontal = state.actionHorizontalPadding),
                            isVerified = profile.isVerified,
                            isAdmin = profile.isAdmin,
                            expanded = state.reliabilityExpanded,
                            onToggle = onReliabilityToggle
                        )
                    }
                }

                if (!state.canViewContent) {
                    item(span = { GridItemSpan(maxLineSpan) }) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 32.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.Lock,
                                contentDescription = null,
                                tint = LocalDevicersColors.current.textSecondary
                            )

                            Text(
                                text = stringResource(
                                    R.string.profile_private_account
                                ),
                                color = LocalDevicersColors.current.textPrimary,
                                style = MaterialTheme.typography.titleMedium
                            )

                            Text(
                                text = stringResource(
                                    R.string.profile_private_description
                                ),
                                color = LocalDevicersColors.current.textSecondary,
                                style = MaterialTheme.typography.bodyMedium
                            )
                        }
                    }
                } else {
                    // Sección de reseñas: solamente para usuarios que tienen acceso al perfil.
                    item(span = { GridItemSpan(maxLineSpan) }) {
                        SectionTab(
                            labelResId = R.string.profile_reviews,
                            isSelected = true,
                            onClick = {},
                            selectedColor = LocalDevicersColors.current.primaryText
                        )
                    }

                    // Mensaje cuando no hay reseñas.
                    if (state.reviews.isEmpty()) {
                        item(span = { GridItemSpan(maxLineSpan) }) {
                            Text(
                                text = stringResource(R.string.public_profile_empty_reviews),
                                color = LocalDevicersColors.current.textSecondary,
                                style = MaterialTheme.typography.bodyMedium
                            )
                        }
                    }

                    // Cuadrícula de reseñas.
                    itemsIndexed(state.reviews) { _, review ->
                        ProfileProductCard(
                            review = review,
                            onClick = { onReviewClick(review.id) }
                        )
                    }

                    // Paginación de reseñas.
                    if (
                        state.hasMoreReviews ||
                        state.loadingMore ||
                        state.loadMoreError != null
                    ) {
                        item(span = { GridItemSpan(maxLineSpan) }) {

                            if (
                                state.hasMoreReviews &&
                                !state.loadingMore &&
                                state.loadMoreError == null
                            ) {
                                LaunchedEffect(state.reviews.size) {
                                    onLoadMoreReviews()
                                }
                            }

                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 16.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                if (state.loadingMore) {
                                    CircularProgressIndicator(
                                        color = LocalDevicersColors.current.primaryText
                                    )
                                } else if (state.loadMoreError != null) {
                                    TextButton(onClick = onLoadMoreReviews) {
                                        Text(
                                            stringResource(R.string.home_feed_retry)
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                state.followError?.let { error ->
                    item(span = { GridItemSpan(maxLineSpan) }) {
                        Text(
                            stringResource(error),
                            color = LocalDevicersColors.current.textSecondary
                        )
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
fun ProfileViewPreview() {
    val username = stringResource(R.string.username_placeholder)
    DevicersAppTheme(darkTheme = false) {
        DevicersScaffold(
            selectedItem = "profile",
            showBottomBar = true,
            topBarStyle = TopBarStyle.Profile,
            topBarUserHandle = username
        ) { padding ->
            ProfileViewContent(
                state = ProfileState(loading = true),
                onFollowClick = {},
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
fun ProfileViewDarkPreview() {
    val username = stringResource(R.string.username_placeholder)
    DevicersAppTheme(darkTheme = true) {
        DevicersScaffold(
            selectedItem = "profile",
            showBottomBar = true,
            topBarStyle = TopBarStyle.Profile,
            topBarUserHandle = username
        ) { padding ->
            ProfileViewContent(
                state = ProfileState(loading = true),
                onFollowClick = {},
                onReviewClick = {},
                modifier = Modifier.padding(padding)
            )
        }
    }
}
