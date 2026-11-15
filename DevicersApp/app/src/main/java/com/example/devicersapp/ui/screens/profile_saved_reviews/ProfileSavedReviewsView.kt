package com.example.devicersapp.ui.screens.profile_saved_reviews

import com.example.devicersapp.ui.screens.profile_saved_reviews.components.ProfileSavedReviewsSkeleton
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.itemsIndexed
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import com.example.devicersapp.ui.utils.profile.ProfileLoadStatus
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalWindowInfo
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.example.devicersapp.R
import com.example.devicersapp.ui.screens.profile_saved_reviews.components.SavedReviewCard
import com.example.devicersapp.ui.theme.DevicersAppTheme
import com.example.devicersapp.ui.theme.LocalDevicersColors
import com.example.devicersapp.ui.utils.adaptive.AppWindowSize
import com.example.devicersapp.ui.utils.profile.ProfileAvatar
import com.example.devicersapp.ui.utils.scaffold.DevicersScaffold
import com.example.devicersapp.ui.utils.tabs.SectionTabsRow
import com.example.devicersapp.ui.utils.navigation.TopBarStyle
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect

/** Renderiza las reseñas guardadas a partir del estado administrado por el ViewModel. */
@Composable
fun ProfileSavedReviewsView(
    onReviewClick: (Int) -> Unit = {},
    onReviewsClick: () -> Unit = {},
    modifier: Modifier = Modifier,
    viewModel: ProfileSavedReviewsViewModel,
    onProfileClick: (String) -> Unit = {}
) {
    val uiState by viewModel.uiState.collectAsState()
    val windowWidth = with(LocalDensity.current) {
        LocalWindowInfo.current.containerSize.width.toDp()
    }
    LaunchedEffect(windowWidth) {
        viewModel.onWindowWidthChanged(windowWidth)
    }

    // Recarga la lista de reseñas guardadas cada vez que la pantalla entra en primer plano (ON_RESUME)
    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) {
        viewModel.loadSavedReviews()
    }

    ProfileSavedReviewsViewContent(
        onProfileClick = onProfileClick,
        state = uiState,
        onRetry = viewModel::loadSavedReviews,
        onReviewsClick = {
            viewModel.onReviewsSelected()
            onReviewsClick()
        },
        // 2. Al tocar la pestaña "Guardados", actualiza la selección visual y recarga Firestore
        onSavedClick = {
            viewModel.onSavedSelected()
            viewModel.loadSavedReviews()
        },
        onReviewClick = onReviewClick,
        modifier = modifier
            .fillMaxSize()
            .background(LocalDevicersColors.current.background)
    )
}

/** Ensambla el encabezado y la cuadrícula de reseñas guardadas del perfil propio. */
@Composable
fun ProfileSavedReviewsViewContent(
    state: ProfileSavedReviewsState,
    onReviewsClick: () -> Unit,
    onSavedClick: () -> Unit,
    onReviewClick: (Int) -> Unit,
    onRetry: () -> Unit = {},
    modifier: Modifier = Modifier,
    onProfileClick: (String) -> Unit = {}
) {
    // Los guardados comparten la distribución del perfil propio, también durante la carga.
    Box(
        modifier = modifier.fillMaxSize(),
        contentAlignment = Alignment.TopCenter
    ) {
        val contentModifier = Modifier
            .fillMaxHeight()
            .fillMaxWidth(state.contentWidthFraction)
        if (state.loading) {
            ProfileSavedReviewsSkeleton(
                state = state,
                onReviewsClick = onReviewsClick,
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
        LazyVerticalGrid(
            columns = GridCells.Fixed(state.reviewColumnCount),
            modifier = contentModifier.padding(
                horizontal = if (state.windowSize == AppWindowSize.Large) 0.dp else 20.dp
            ),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            item(span = { GridItemSpan(maxLineSpan) }) {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Spacer(modifier = Modifier.height(16.dp))
                    ProfileAvatar(
                        onProfileClick = onProfileClick,
                        profileId = profile.id,
                        avatarResId = profile.avatarResId,
                        imageUrl = state.profileImageUrl,
                        modifier = Modifier.size(84.dp),
                        isVerified = profile.isVerified,
                        isBirthday = profile.isBirthday
                    )
                    Spacer(modifier = Modifier.height(16.dp))
                    if (state.email.isNotBlank()) {
                        Text(
                            text = state.email,
                            color = LocalDevicersColors.current.textPrimary,
                            style = MaterialTheme.typography.titleMedium
                        )
                    }
                    Spacer(modifier = Modifier.height(16.dp))
                    SectionTabsRow(
                        startLabelResId = R.string.profile_reviews,
                        endLabelResId = R.string.profile_saved,
                        isStartSelected = state.isReviewsSelected,
                        onStartClick = onReviewsClick,
                        onEndClick = onSavedClick,
                        selectedColor = LocalDevicersColors.current.primaryText
                    )
                    Spacer(modifier = Modifier.height(18.dp))
                }
            }
            if (state.savedReviews.isEmpty()) {
                item(span = { GridItemSpan(maxLineSpan) }) {
                    Text(
                        stringResource(R.string.profile_saved_empty_reviews),
                        color = LocalDevicersColors.current.textSecondary,
                        style = MaterialTheme.typography.bodyMedium
                    )
                }
            }
            itemsIndexed(state.savedReviews) {
                _,
                savedReview ->
                SavedReviewCard(
                    onProfileClick = onProfileClick,
                    review = savedReview,
                    onClick = { onReviewClick(savedReview.id) })
            }
            item(span = { GridItemSpan(maxLineSpan) }) {
                Spacer(modifier = Modifier.height(110.dp))
            }
        }
    }
}

/** Muestra las reseñas guardadas en tema claro. */
@Composable
@Preview(
    showBackground = true,
    heightDp = 1000
)
fun ProfileSavedReviewsViewPreview() {
    DevicersAppTheme(darkTheme = false) {
        DevicersScaffold(
            selectedItem = "profile",
            showBottomBar = true,
            topBarStyle = TopBarStyle.Profile,
            topBarUserHandleResId = R.string.profile_handle
        ) { innerPadding ->
            ProfileSavedReviewsViewContent(
                modifier = Modifier.padding(top = innerPadding.calculateTopPadding()),
                state = ProfileSavedReviewsState(
                    profile = com.example.devicersapp.ui.models.ProfileContent(
                        id = "1",
                        avatarResId = R.drawable.no_pfp_icon,
                        handleResId = R.string.profile_handle,
                        biographyResId = R.string.profile_biography,
                        stats = emptyList()
                    ),
                    savedReviews = emptyList()
                ),
                onReviewsClick = {},
                onSavedClick = {},
                onReviewClick = {}
            )
        }
    }
}

/** Muestra las reseñas guardadas en tema oscuro. */
@Composable
@Preview(
    showBackground = true,
    heightDp = 1000
)
fun ProfileSavedReviewsViewDarkPreview() {
    DevicersAppTheme(darkTheme = true) {
        DevicersScaffold(
            selectedItem = "profile",
            showBottomBar = true,
            topBarStyle = TopBarStyle.Profile,
            topBarUserHandleResId = R.string.profile_handle
        ) { innerPadding ->
            ProfileSavedReviewsViewContent(
                modifier = Modifier.padding(top = innerPadding.calculateTopPadding()),
                state = ProfileSavedReviewsState(
                    profile = com.example.devicersapp.ui.models.ProfileContent(
                        id = "1",
                        avatarResId = R.drawable.no_pfp_icon,
                        handleResId = R.string.profile_handle,
                        biographyResId = R.string.profile_biography,
                        stats = emptyList()
                    ),
                    savedReviews = emptyList()
                ),
                onReviewsClick = {},
                onSavedClick = {},
                onReviewClick = {}
            )
        }
    }
}
