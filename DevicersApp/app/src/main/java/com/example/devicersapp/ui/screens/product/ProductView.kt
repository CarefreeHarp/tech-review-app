package com.example.devicersapp.ui.screens.product

import com.example.devicersapp.ui.screens.product.components.ProductSkeleton

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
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
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.example.devicersapp.R
import com.example.devicersapp.ui.models.ProductInfo
import com.example.devicersapp.ui.screens.product.components.ProductImageCard
import com.example.devicersapp.ui.screens.product.components.RatingSummary
import com.example.devicersapp.ui.screens.product.components.ReviewCard
import com.example.devicersapp.ui.screens.product.components.ProductChatButton
import com.example.devicersapp.ui.screens.product.components.ProductChatSheet
import com.example.devicersapp.ui.screens.product.components.ReviewSummaryCard
import com.example.devicersapp.ui.utils.adaptive.AppWindowSize
import com.example.devicersapp.ui.theme.CardMetadataText
import com.example.devicersapp.ui.theme.DevicersAppTheme
import com.example.devicersapp.ui.theme.LocalDevicersColors
import com.example.devicersapp.ui.theme.SearchHeadingText
import com.example.devicersapp.ui.utils.form.FormError
import com.example.devicersapp.ui.utils.form.errorShake
import androidx.compose.ui.platform.LocalContext
import com.example.devicersapp.ui.screens.product.components.ProductStoresSection
import com.example.devicersapp.ui.utils.intents.openWebPage

/**
 * Configura el detalle del producto y observa su estado desde el ViewModel.
 */
@Composable
fun ProductView(
    productId: Int,
    onViewMoreClick: (Int) -> Unit = {},
    onRateClick: (Int) -> Unit = {},
    modifier: Modifier = Modifier,
    viewModel: ProductViewModel,
    onProfileClick: (String) -> Unit = {}
) {
    val uiState by viewModel.uiState.collectAsState()
    val windowWidth = with(LocalDensity.current) {
        LocalWindowInfo.current.containerSize.width.toDp()
    }
    LaunchedEffect(windowWidth) {
        viewModel.onWindowWidthChanged(windowWidth)
    }

    LaunchedEffect(productId) {
        viewModel.loadProduct(productId)
    }
    val context = LocalContext.current

    ProductViewContent(
        onProfileClick = onProfileClick,
        state = uiState,
        onRateClick = { viewModel.onRateProduct(onRateClick) },
        onViewMoreClick = onViewMoreClick,
        onRetry = {
            viewModel.loadProduct(productId)
        },
        onSummarizeClick = viewModel::summarizeReviews,
        onChatOpen = viewModel::openChat,
        onChatClose = viewModel::closeChat,
        onChatQuestionChange = viewModel::onChatDraftChange,
        onChatSend = viewModel::sendChatQuestion,
        // La página de la tienda se abre en el navegador mediante un Intent ACTION_VIEW.
        onStoreClick = { url -> context.openWebPage(url) },
        modifier = modifier
            .fillMaxSize()
            .background(
                LocalDevicersColors.current.background
            )
    )
}

/**
 * Muestra los datos del producto y sus reseñas.
 *
 * @param onStoreClick Acción solicitada con la dirección de la tienda que se debe abrir.
 */
@Composable
fun ProductViewContent(
    state: ProductState,
    onRateClick: (Int) -> Unit,
    onViewMoreClick: (Int) -> Unit,
    onRetry: () -> Unit,
    modifier: Modifier = Modifier,
    onProfileClick: (String) -> Unit = {},
    onSummarizeClick: () -> Unit = {},
    onChatOpen: () -> Unit = {},
    onChatClose: () -> Unit = {},
    onChatQuestionChange: (String) -> Unit = {},
    onChatSend: (String?) -> Unit = {},
    onStoreClick: (String) -> Unit = {}
) {
    val colors = LocalDevicersColors.current

    // El header de navegación está fuera de este contenedor; los márgenes afectan solo al detalle.
    Box(
        modifier = modifier.fillMaxSize(),
        contentAlignment = Alignment.TopCenter
    ) {
        val contentModifier = Modifier
            .fillMaxHeight()
            .fillMaxWidth(state.contentWidthFraction)
        if (state.isLoading) {

            ProductSkeleton(
                modifier = contentModifier,
                state = state
            )

            return@Box
        }

        if (state.errorMessage != null || state.errorMessageResId != null) {

            Column(
                modifier = contentModifier
                    .fillMaxSize()
                    .padding(horizontal = 32.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center
            ) {

                Text(
                    text = stringResource(R.string.remote_product_load_error),
                    color = colors.textPrimary,
                    style = MaterialTheme.typography.titleMedium
                )

                Spacer(
                    modifier = Modifier.height(8.dp)
                )

                Text(
                    text = state.errorMessageResId?.let { stringResource(it) } ?: state.errorMessage.orEmpty(),
                    color = colors.textSecondary,
                    style = MaterialTheme.typography.bodyMedium
                )

                Spacer(
                    modifier = Modifier.height(20.dp)
                )

                Button(
                    onClick = onRetry
                ) {
                    Text(
                        text = stringResource(R.string.home_feed_retry)
                    )
                }
            }

            return@Box
        }

        val product = state.product ?: return@Box

        Column(
            modifier = contentModifier
                .testTag("product_screen")
                .padding(horizontal = if (state.windowSize == AppWindowSize.Compact) 20.dp else 0.dp)
        ) {

            Text(
                text = product.name,
                modifier = Modifier.testTag("product_name"),
                color = colors.textPrimary,
                style = MaterialTheme.typography.headlineSmall
            )

            Spacer(
                modifier = Modifier.height(2.dp)
            )

            if (!product.model.isNullOrBlank()) {
                Text(
                    text = product.model,
                    modifier = Modifier.testTag("product_model"),
                    color = colors.textSecondary,
                    style = CardMetadataText
                )
            }

            Spacer(
                modifier = Modifier.height(4.dp)
            )

            HorizontalDivider(
                modifier = Modifier.fillMaxWidth(),
                thickness = 3.dp,
                color = colors.border
            )

            LazyColumn(modifier = Modifier.testTag("product_reviews")) {

                item {

                    Spacer(
                        modifier = Modifier.height(18.dp)
                    )

                    ProductImageCard(
                        product = product
                    )

                    if (!product.description.isNullOrBlank()) {

                        Spacer(
                            modifier = Modifier.height(18.dp)
                        )

                        Text(
                            text = product.description,
                            modifier = Modifier.testTag("product_description"),
                            color = colors.textSecondary,
                            style = MaterialTheme.typography.bodyMedium
                        )
                    }

                    if (state.stores.isNotEmpty()) {
                        Spacer(
                            modifier = Modifier.height(20.dp)
                        )
                        ProductStoresSection(
                            stores = state.stores,
                            onStoreClick = onStoreClick
                        )
                    }

                    Spacer(
                        modifier = Modifier.height(24.dp)
                    )

                    Box(
                        modifier = Modifier.fillMaxWidth(),
                        contentAlignment = Alignment.TopCenter
                    ) {
                        RatingSummary(
                            averageRating = state.globalAverageRating,
                            reviewCount = state.globalRatingCount,
                            distribution = state.globalRatingDistribution,
                            modifier = Modifier.fillMaxWidth(
                                state.ratingWidthFraction
                            )
                        )
                    }

                    Spacer(
                        modifier = Modifier.height(16.dp)
                    )

                    ReviewSummaryCard(
                        state = state,
                        onSummarizeClick = onSummarizeClick
                    )

                    Spacer(
                        modifier = Modifier.height(24.dp)
                    )

                    state.reviewCheckErrorResId?.let { message ->
                        FormError(messages = listOf(stringResource(message)))
                        Spacer(modifier = Modifier.height(12.dp))
                    }

                    Button(
                        onClick = {
                            onRateClick(product.id)
                        },
                        enabled = !state.isCheckingReview,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(52.dp)
                            .errorShake(state.reviewCheckErrorResId != null),
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = colors.primary,
                            contentColor = colors.textOnPrimary
                        )
                    ) {

                        Text(
                            text = stringResource(
                                R.string.product_rate
                            ),
                            style = MaterialTheme.typography.labelLarge
                        )
                    }

                    Spacer(
                        modifier = Modifier.height(28.dp)
                    )

                    if (state.reviews.isNotEmpty()) {
                        Text(
                            text = stringResource(R.string.product_top_reviews),
                            color = colors.textPrimary,
                            style = SearchHeadingText
                        )
                        Spacer(modifier = Modifier.height(14.dp))
                    }

                    Spacer(
                        modifier = Modifier.height(14.dp)
                    )
                }

                items(
                    items = state.reviews,
                    key = { review ->
                        review.id
                    }
                ) { review ->

                    ReviewCard(
                        onProfileClick = onProfileClick,
                        review = review,
                        onViewMoreClick = {
                            onViewMoreClick(review.id)
                        }
                    )

                    Spacer(
                        modifier = Modifier.height(14.dp)
                    )
                }

                item {

                    Spacer(
                        modifier = Modifier.height(110.dp)
                    )
                }
            }
        }

        // El chat con IA se abre desde un botón flotante para no ocupar espacio en el detalle.
        // Conserva la separación del asistente de productos respecto a la barra de navegación.
        ProductChatButton(
            onClick = onChatOpen,
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(end = 20.dp, bottom = 122.dp)
        )

        ProductChatSheet(
            state = state,
            onDismiss = onChatClose,
            onQuestionChange = onChatQuestionChange,
            onSend = onChatSend,
            onReviewClick = { reviewId ->
                onChatClose()
                onViewMoreClick(reviewId)
            }
        )
    }
}

@Preview(showBackground = true, heightDp = 900)
@Composable
fun ProductViewPreview() {
    DevicersAppTheme(darkTheme = false) {
        ProductViewContent(
            state = ProductState(
                product = ProductInfo(
                    id = 1,
                    categoryId = 1,
                    brandId = 1,
                    name = stringResource(R.string.product_title),
                    model = stringResource(R.string.product_brand_label),
                    description = stringResource(R.string.review_reply_text_two),
                    imageUrl = null,
                    releaseDate = null,
                    specifications = null,
                    isActive = true,
                    createdAt = "2026-01-01T00:00:00Z",
                    updatedAt = "2026-01-01T00:00:00Z"
                ),
                globalAverageRating = 4.5,
                globalRatingCount = 12,
                globalRatingDistribution = mapOf(5 to 8, 4 to 2, 3 to 1, 2 to 1, 1 to 0)
            ),
            onRateClick = {},
            onViewMoreClick = {},
            onRetry = {}
        )
    }
}
