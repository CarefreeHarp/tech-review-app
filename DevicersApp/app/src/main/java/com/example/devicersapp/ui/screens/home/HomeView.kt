package com.example.devicersapp.ui.screens.home

import com.example.devicersapp.ui.utils.chat.ReviewShareSheet
import com.example.devicersapp.ui.utils.superlike.SuperlikeDialog
import androidx.compose.ui.platform.LocalUriHandler
import android.content.ActivityNotFoundException
import com.example.devicersapp.ui.screens.home.components.BirthdayGreeting
import com.example.devicersapp.ui.screens.home.components.HomeSkeleton
import com.example.devicersapp.ui.screens.home.components.ProductRequestConfirmation
import com.example.devicersapp.ui.theme.LocalDevicersColors
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.TextButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalWindowInfo
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.example.devicersapp.R
import com.example.devicersapp.ui.models.FeedReviewContent
import com.example.devicersapp.ui.screens.home.components.FeedReviewItem
import com.example.devicersapp.ui.screens.home.components.HomeFeedErrorMessage
import com.example.devicersapp.ui.theme.DevicersAppTheme
import com.example.devicersapp.ui.utils.adaptive.AppWindowSize
import com.example.devicersapp.ui.utils.celebration.CelebrationParticles
import com.example.devicersapp.ui.utils.scaffold.DevicersScaffold
import com.example.devicersapp.ui.screens.home.components.HomeTabs
import com.example.devicersapp.ui.utils.navigation.TopBarStyle
import com.example.devicersapp.ui.utils.refresh.DevicersPullToRefresh
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll

/**
 * Configura la pantalla principal y observa su estado desde el ViewModel.
 *
 * @param onProductClick Acción solicitada al abrir el detalle de un artículo reseñado.
 * @param onReviewClick Acción solicitada al abrir el detalle de una reseña.
 * @param onCommentClick Acción solicitada al abrir los comentarios de una reseña.
 * @param modifier Modificador aplicado al contenedor de la pantalla.
 * @param viewModel ViewModel que conserva el estado de la pantalla.
 */
@Composable
fun HomeView(
    onProductClick: (Int) -> Unit = {},
    onReviewClick: (Int) -> Unit = {},
    onCommentClick: (Int) -> Unit = {},
    modifier: Modifier = Modifier,
    viewModel: HomeViewModel,
    onProfileClick: (String) -> Unit = {},
    onMapClick: () -> Unit = {},
    productRequestSent: Boolean = false,
    onProductRequestEventConsumed: () -> Unit = {}
) {
    val uiState by viewModel.uiState.collectAsState()
    // La vista mide la ventana; el ViewModel conserva la decisión de presentación en HomeState.
    val windowWidth = with(LocalDensity.current) {
        LocalWindowInfo.current.containerSize.width.toDp()
    }
    LaunchedEffect(windowWidth) {
        viewModel.onWindowWidthChanged(windowWidth)
    }
    LaunchedEffect(productRequestSent) {
        if (productRequestSent) {
            viewModel.showProductRequestConfirmation()
            onProductRequestEventConsumed()
        }
    }
    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) { viewModel.onResume() }
    LifecycleEventEffect(Lifecycle.Event.ON_STOP) { viewModel.onStop() }

    val uriHandler = LocalUriHandler.current
    LaunchedEffect(uiState.checkoutUrl) {
        uiState.checkoutUrl?.let { url ->
            try {
                uriHandler.openUri(url)
                viewModel.clearCheckoutUrl()
            } catch (error: IllegalArgumentException) {
                viewModel.onCheckoutOpenFailed()
            } catch (error: ActivityNotFoundException) {
                viewModel.onCheckoutOpenFailed()
            }
        }
    }
    uiState.superlikeReviewId?.let { reviewId ->
        SuperlikeDialog(
            balance = uiState.superlikeBalance,
            purchaseOnly = false,
            reviewCount = uiState.superlikeCounts[reviewId] ?: 0,
            packages = uiState.superlikePackages,
            alreadyGiven = reviewId in uiState.superlikedIds,
            paymentStatus = uiState.superlikePaymentStatus,
            inProgress = uiState.superlikeInProgress || (!uiState.superlikeBalanceLoaded && !uiState.superlikeError),
            error = uiState.superlikeError,
            onGive = viewModel::giveSuperlike,
            onPurchase = viewModel::purchaseSuperlikes,
            onDismiss = viewModel::closeSuperlikes
        )
    }

    HomeViewContent(
        onProfileClick = onProfileClick,
        state = uiState,
        onShareDismiss = viewModel::closeReviewShare,
        onShareToChat = viewModel::shareReviewTo,
        onForYouClick = viewModel::onForYouClick,
        onFollowingClick = viewModel::onFollowingClick,
        onMapClick = onMapClick,
        onRetryClick = viewModel::onRetryClick,
        onRefresh = viewModel::onRefresh,
        onLoadMoreReviews = viewModel::loadMoreReviews,
        onProductClick = onProductClick,
        onReviewClick = onReviewClick,
        onLikeClick = viewModel::onLikeClick,
        onSuperlikeClick = viewModel::openSuperlikes,
        onDislikeClick = viewModel::onDislikeClick,
        onBookmarkClick = viewModel::onBookmarkClick, // CONEXIÓN AL VIEWMODEL
        onCommentClick = onCommentClick,
        onSendClick = { viewModel.openReviewShare(it.reviewId) },
        onBirthdayGreetingDismiss = viewModel::onBirthdayGreetingDismiss,
        onHolidayAnimationFinished = viewModel::onHolidayAnimationFinished,
        onProductRequestConfirmationDismiss = viewModel::dismissProductRequestConfirmation,
        modifier = modifier
            .fillMaxSize()
            .background(LocalDevicersColors.current.background)
    )
}

/**
 * Muestra las pestañas del feed y, según el estado, la carga, el error o la lista de reseñas.
 *
 * @param onLikeClick Acción solicitada al dar o quitar el like de la reseña con el ID recibido.
 * @param onBirthdayGreetingDismiss Acción solicitada al cerrar el saludo de cumpleaños.
 * @param onHolidayAnimationFinished Aviso de que terminó de caer la lluvia de adornos de la festividad.
 * @param onRefresh Acción solicitada al deslizar hacia abajo sobre el feed para recargarlo.
 */
@Composable
fun HomeViewContent(
    state: HomeState,
    onShareDismiss: () -> Unit = {},
    onShareToChat: (String) -> Unit = {},
    onForYouClick: () -> Unit,
    onFollowingClick: () -> Unit,
    onRetryClick: () -> Unit,
    onRefresh: () -> Unit = {},
    onLoadMoreReviews: () -> Unit = {},
    onProductClick: (Int) -> Unit,
    onReviewClick: (Int) -> Unit,
    onLikeClick: (Int) -> Unit,
    onSuperlikeClick: (Int) -> Unit = {},
    onDislikeClick: (Int) -> Unit = {},
    onBookmarkClick: (Int) -> Unit, // NUEVO PARÁMETRO
    onCommentClick: (Int) -> Unit,
    onSendClick: (FeedReviewContent) -> Unit,
    modifier: Modifier = Modifier,
    onProfileClick: (String) -> Unit = {},
    onMapClick: () -> Unit = {},
    onBirthdayGreetingDismiss: () -> Unit = {},
    onHolidayAnimationFinished: () -> Unit = {},
    onProductRequestConfirmationDismiss: () -> Unit = {}
) {
    if (state.showProductRequestConfirmation) {
        ProductRequestConfirmation(onDismiss = onProductRequestConfirmationDismiss)
    }

    ReviewShareSheet(
        state.share,
        onShareDismiss,
        onShareToChat
    )

    // El saludo es un diálogo: se superpone al feed sin cambiar su disposición.
    state.birthdayGreetingUsername?.let { username ->
        BirthdayGreeting(
            username = username,
            onDismiss = onBirthdayGreetingDismiss
        )
    }

    val colors = LocalDevicersColors.current

    // En ventanas grandes los márgenes abarcan las pestañas y todas las reseñas del feed.
    Box(
        modifier = modifier.fillMaxSize().testTag("home_screen"),
        contentAlignment = Alignment.TopCenter
    ) {
        Column(
            modifier = Modifier
                .fillMaxHeight()
                .fillMaxWidth(state.contentWidthFraction)
                .padding(horizontal = if (state.windowSize == AppWindowSize.Large) 0.dp else 20.dp)
        ) {
            if (state.notificationCheckFailed) Text(
                stringResource(R.string.chat_notification_error),
                color = colors.textSecondary,
                style = MaterialTheme.typography.bodySmall
            )
            Spacer(modifier = Modifier.height(8.dp))
            HomeTabs(
                isForYouSelected = state.isForYouSelected,
                onForYouClick = onForYouClick,
                onMapClick = onMapClick,
                onFollowingClick = onFollowingClick
            )

            Spacer(modifier = Modifier.height(12.dp))

            HorizontalDivider(
                modifier = Modifier.fillMaxWidth(),
                thickness = 3.dp,
                color = colors.border
            )

            // Solo el feed recibe el gesto de recarga; las pestañas quedan fijas encima.
            DevicersPullToRefresh(
                isRefreshing = state.isRefreshing,
                onRefresh = onRefresh,
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
            ) {
                when {
                    state.isLoading -> HomeSkeleton(
                        modifier = Modifier.fillMaxSize(),
                        state = state
                    )

                    state.errorMessageResId != null -> {
                        // El desplazamiento permite deslizar para recargar también desde el mensaje de error.
                        Column(modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState())) {
                            HomeFeedErrorMessage(
                                messageResId = state.errorMessageResId,
                                onRetryClick = onRetryClick
                            )
                        }
                    }

                    state.feedReviews.isEmpty() -> {
                        Column(modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState())) {
                            Text(
                                text = stringResource(R.string.home_feed_empty),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 32.dp),
                                color = colors.textSecondary,
                                style = MaterialTheme.typography.bodyMedium,
                                textAlign = TextAlign.Center
                            )
                        }
                    }

                    else -> {
                        LazyColumn(modifier = Modifier.fillMaxSize()) {
                            item {
                                Spacer(modifier = Modifier.height(20.dp))
                            }

                            itemsIndexed(
                                items = state.feedReviews,
                                key = { _, review -> review.reviewId }
                            ) { index, review ->
                                FeedReviewItem(
                                    onProfileClick = onProfileClick,
                                    review = review,
                                    state = state,
                                    onProductClick = {
                                        onProductClick(review.productId)
                                    },
                                    onViewMoreClick = {
                                        onReviewClick(review.reviewId)
                                    },
                                    onLikeClick = {
                                        onLikeClick(review.reviewId)
                                    },
                                    onSuperlikeClick = { onSuperlikeClick(review.reviewId) },
                                    onDislikeClick = {
                                        onDislikeClick(review.reviewId)
                                    },
                                    onCommentClick = {
                                        onCommentClick(review.reviewId)
                                    },
                                    onSendClick = {
                                        onSendClick(review)
                                    },
                                    onBookmarkClick = {
                                        onBookmarkClick(review.reviewId) // CONECTADO
                                    }
                                )

                                if (index < state.feedReviews.lastIndex) {
                                    Spacer(modifier = Modifier.height(20.dp))

                                    HorizontalDivider(
                                        modifier = Modifier.fillMaxWidth(),
                                        thickness = 1.dp,
                                        color = colors.border
                                    )

                                    Spacer(modifier = Modifier.height(20.dp))
                                }
                            }

                            if (state.hasMoreReviews || state.isLoadingMore || state.loadMoreError != null) {
                                item(key = "more_reviews") {
                                    if (state.hasMoreReviews && !state.isLoadingMore && state.loadMoreError == null) {
                                        LaunchedEffect(state.feedReviews.size) { onLoadMoreReviews() }
                                    }
                                    Box(
                                        modifier = Modifier.fillMaxWidth().padding(vertical = 16.dp),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        if (state.isLoadingMore) {
                                            CircularProgressIndicator(color = colors.primaryText)
                                        } else if (state.loadMoreError != null) {
                                            TextButton(onClick = onLoadMoreReviews) {
                                                Text(stringResource(R.string.home_feed_retry))
                                            }
                                        }
                                    }
                                }
                            }

                            item {
                                Spacer(modifier = Modifier.height(110.dp))
                            }
                        }
                    }
                }
            }
        }

        // Se dibuja después del feed para caer por encima; el Canvas no intercepta toques, así que no bloquea la lista.
        if (state.playHolidayAnimation && state.holiday != null) {
            CelebrationParticles(
                particleResIds = state.holiday.particleResIds,
                repeat = false,
                onFinished = onHolidayAnimationFinished
            )
        }
    }
}

/** Muestra una vista previa de la pantalla principal en el tema claro. */
@Composable
@Preview(
    showBackground = true,
    heightDp = 900
)
fun HomeViewPreview() {
    DevicersAppTheme(darkTheme = false) {
        DevicersScaffold(
            selectedItem = "home",
            showBottomBar = true,
            topBarStyle = TopBarStyle.Authentication
        ) { innerPadding ->
            HomeViewContent(
                modifier = Modifier.padding(
                    top = innerPadding.calculateTopPadding()
                ),
                state = HomeState(feedReviews = emptyList()),
                onForYouClick = {},
                onFollowingClick = {},
                onRetryClick = {},
                onProductClick = {},
                onReviewClick = {},
                onLikeClick = {},
                onBookmarkClick = {}, // AGREGADO
                onCommentClick = {},
                onSendClick = {}
            )
        }
    }
}

/** Muestra una vista previa de la pantalla principal en el tema oscuro. */
@Composable
@Preview(
    showBackground = true,
    heightDp = 900
)
fun HomeViewDarkPreview() {
    DevicersAppTheme(darkTheme = true) {
        DevicersScaffold(
            selectedItem = "home",
            showBottomBar = true,
            topBarStyle = TopBarStyle.Authentication
        ) { innerPadding ->
            HomeViewContent(
                modifier = Modifier.padding(
                    top = innerPadding.calculateTopPadding()
                ),
                state = HomeState(feedReviews = emptyList()),
                onForYouClick = {},
                onFollowingClick = {},
                onRetryClick = {},
                onProductClick = {},
                onReviewClick = {},
                onLikeClick = {},
                onBookmarkClick = {}, // AGREGADO
                onCommentClick = {},
                onSendClick = {}
            )
        }
    }
}
