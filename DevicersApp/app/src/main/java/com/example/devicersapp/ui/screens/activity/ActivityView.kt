package com.example.devicersapp.ui.screens.activity

import com.example.devicersapp.ui.utils.adaptive.AppWindowSize
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.platform.LocalWindowInfo
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.Alignment
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.Box
import com.example.devicersapp.ui.theme.LocalDevicersColors

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.ui.res.stringResource
import com.example.devicersapp.R
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.collectAsState
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.example.devicersapp.ui.models.ActivityContent
import com.example.devicersapp.ui.models.ActivityGroupContent
import com.example.devicersapp.ui.models.ActivityType
import com.example.devicersapp.ui.screens.activity.components.ActivitySkeleton
import com.example.devicersapp.ui.screens.activity.components.ActivityCard
import com.example.devicersapp.ui.screens.activity.components.ActivitySection
import com.example.devicersapp.ui.theme.DevicersAppTheme
import com.example.devicersapp.ui.utils.scaffold.DevicersScaffold
import com.example.devicersapp.ui.utils.navigation.TopBarStyle
import com.example.devicersapp.ui.utils.refresh.DevicersPullToRefresh

/** Configura la pantalla de actividad y observa su estado desde el ViewModel. */
@Composable
fun ActivityView(
    onReviewClick: (Int) -> Unit = {},
    onProfileClick: (String) -> Unit = {},
    modifier: Modifier = Modifier,
    viewModel: ActivityViewModel
) {
    val uiState by viewModel.uiState.collectAsState()
    val windowWidth = with(LocalDensity.current) {
        LocalWindowInfo.current.containerSize.width.toDp()
    }
    LaunchedEffect(windowWidth) {
        viewModel.onWindowWidthChanged(windowWidth)
    }
    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) { viewModel.loadActivity() }

    ActivityViewContent(
        onProfileClick = onProfileClick,
        state = uiState,
        onFollow = viewModel::onFollowClick,
        onRespondToRequest = viewModel::onFollowRequestResponse,
        onRetry = viewModel::loadActivity,
        onRefresh = viewModel::onRefresh,
        onActivityClick = { activity ->
            when (activity.type) {
                ActivityType.SUPERLIKE_PURCHASE -> Unit
                ActivityType.LIKE,
                ActivityType.DISLIKE,
                ActivityType.COMMENT ->
                    onReviewClick(requireNotNull(activity.targetReviewId))
                ActivityType.FOLLOW,
                ActivityType.FOLLOW_REQUEST,
                ActivityType.FOLLOW_REQUEST_ACCEPTED ->
                    onProfileClick(requireNotNull(activity.targetProfileId))
            }
        },
        modifier = modifier
            .fillMaxSize()
            .background(LocalDevicersColors.current.background)
    )
}

/**
 * Ensambla la lista agrupada de eventos de actividad.
 *
 * @param state Estado inmutable con los grupos y seguimientos visibles.
 * @param onFollow Acción solicitada al seleccionar seguir.
 * @param onActivityClick Acción solicitada al abrir el destino de una notificación.
 * @param modifier Modificador aplicado al contenido.
 * @param onRefresh Acción solicitada al deslizar hacia abajo sobre la lista para recargarla.
 */
@Composable
fun ActivityViewContent(
    state: ActivityState,
    onFollow: (String) -> Unit,
    onActivityClick: (ActivityContent) -> Unit,
    modifier: Modifier = Modifier,
    onProfileClick: (String) -> Unit = {},
    onRetry: () -> Unit = {},
    onRespondToRequest: (String, Boolean) -> Unit = { _, _ -> },
    onRefresh: () -> Unit = {}
) {
    val colors = LocalDevicersColors.current
    // Centra el contenido dentro de los márgenes definidos por el estado de pantalla.
    Box(
        modifier = modifier.fillMaxSize(),
        contentAlignment = Alignment.TopCenter
    ) {
        val contentModifier = Modifier
            .fillMaxHeight()
            .fillMaxWidth(state.contentWidthFraction)
        if (state.loading) {
            ActivitySkeleton(
                modifier = contentModifier,
                state = state
            )
            return@Box
        }
        DevicersPullToRefresh(
            isRefreshing = state.refreshing,
            onRefresh = onRefresh,
            modifier = contentModifier
        ) {
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = if (state.windowSize == AppWindowSize.Compact) 20.dp else 0.dp),
                contentPadding = PaddingValues(bottom = 110.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                item {
                    state.followError?.let {
                        Text(
                            stringResource(it),
                            color = colors.textSecondary
                        )
                    }
                    state.requestError?.let { error ->
                        Text(
                            text = stringResource(error),
                            color = colors.textSecondary
                        )
                    }
                    state.error?.let { error ->
                        Text(stringResource(error))
                        TextButton(onClick = onRetry) { Text(stringResource(R.string.discovery_retry)) }
                    }
                    if (!state.loading && state.error == null && state.activityGroups.isEmpty()) {
                        Text(stringResource(R.string.discovery_activity_empty))
                    }
                }
                state.activityGroups.forEachIndexed {
                    groupIndex,
                    group ->
                    item(key = "${group.id}_header") {
                        ActivitySection(titleResId = group.titleResId)
                    }
                    items(
                        items = group.notifications,
                        key = { activity -> activity.id }
                    ) { activity ->
                        // Cada actividad es un ítem independiente para que LazyColumn la componga bajo demanda.
                        ActivityCard(
                            onProfileClick = onProfileClick,
                            activity = activity,
                            state = state,
                            profileImageUrl = state.profileImages[activity.actorProfileId.toIntOrNull()],
                            actorName = state.actorNames[activity.actorProfileId.toIntOrNull()].orEmpty(),
                            isActorVerified = activity.actorProfileId.toIntOrNull() in state.verifiedActorIds,
                            isActorBirthday = activity.actorProfileId.toIntOrNull() in state.birthdayActorIds,
                            productName = state.productNames[activity.targetReviewId],
                            isFollowed = activity.actorProfileId.toIntOrNull() in state.followedUserIds,
                            followEnabled = !state.loading && state.currentProfile != null &&
                                activity.actorProfileId.toIntOrNull() != state.currentProfile.id &&
                                activity.actorProfileId.toIntOrNull() !in state.followsInProgress,
                            onFollow = { onFollow(activity.actorProfileId) },
                            requestPending = activity.type == ActivityType.FOLLOW_REQUEST &&
                                activity.actorProfileId.toIntOrNull() in state.pendingRequestUserIds,
                            requestActionEnabled = !state.loading &&
                                activity.actorProfileId.toIntOrNull() !in state.requestsInProgress,
                            onAcceptRequest = { onRespondToRequest(activity.actorProfileId, true) },
                            onRejectRequest = { onRespondToRequest(activity.actorProfileId, false) },
                            onClick = { onActivityClick(activity) },
                            isHighlighted = groupIndex == 0
                        )
                    }
                }
            }
        }
    }
}

/** Muestra una vista previa de la pantalla de actividad en el tema claro. */
@Composable
@Preview(
    showBackground = true,
    heightDp = 900
)
fun ActivityScreenPreview() {
    DevicersAppTheme(darkTheme = false) {
        DevicersScaffold(
            selectedItem = "activity",
            showBottomBar = true,
            topBarStyle = TopBarStyle.Activity
        ) { innerPadding ->
            ActivityViewContent(
                state = ActivityState(
                    activityGroups = emptyList()
                ),
                onFollow = {},
                onActivityClick = {},
                modifier = Modifier
                    .padding(
                        top = innerPadding.calculateTopPadding()
                    )
                    .fillMaxSize()
                    .background(LocalDevicersColors.current.background)
            )
        }
    }
}

/** Muestra una vista previa de la pantalla de actividad en el tema oscuro. */
@Composable
@Preview(
    showBackground = true,
    heightDp = 900
)
fun ActivityScreenDarkPreview() {
    DevicersAppTheme(darkTheme = true) {
        DevicersScaffold(
            selectedItem = "activity",
            showBottomBar = true,
            topBarStyle = TopBarStyle.Activity
        ) { innerPadding ->
            ActivityViewContent(
                state = ActivityState(
                    activityGroups = emptyList()
                ),
                onFollow = {},
                onActivityClick = {},
                modifier = Modifier
                    .padding(
                        top = innerPadding.calculateTopPadding()
                    )
                    .fillMaxSize()
                    .background(LocalDevicersColors.current.background)
            )
        }
    }
}
