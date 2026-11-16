package com.example.devicersapp.ui.screens.create_review

import com.example.devicersapp.ui.screens.create_review.components.CreateReviewSkeleton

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
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalWindowInfo
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.example.devicersapp.R
import com.example.devicersapp.ui.models.ProductInfo
import com.example.devicersapp.ui.screens.create_review.components.CategoryChipRow
import com.example.devicersapp.ui.screens.create_review.components.ProductMissingCard
import com.example.devicersapp.ui.screens.create_review.components.ProductReviewItem
import com.example.devicersapp.ui.theme.LocalDevicersColors
import com.example.devicersapp.ui.theme.SearchHeadingText
import com.example.devicersapp.ui.utils.adaptive.AppWindowSize
import com.example.devicersapp.ui.utils.navigation.SearchBar
import com.example.devicersapp.ui.utils.refresh.DevicersPullToRefresh

/** Configura la pantalla para crear una reseña y observa su estado desde el ViewModel. */
@Composable
fun CreateReviewView(
    onProductClick: (ProductInfo) -> Unit = {},
    onRequestProductClick: () -> Unit = {},
    modifier: Modifier = Modifier,
    viewModel: CreateReviewViewModel
) {
    val uiState by viewModel.uiState.collectAsState()
    val windowWidth = with(LocalDensity.current) {
        LocalWindowInfo.current.containerSize.width.toDp()
    }
    LaunchedEffect(windowWidth) {
        viewModel.onWindowWidthChanged(windowWidth)
    }

    CreateReviewViewContent(
        state = uiState,
        onSearchTextChange = viewModel::onSearchTextChange,
        onCategoryChange = viewModel::onCategoryChange,
        onProductClick = { product ->
            viewModel.onProductSelected(
                product = product,
                onAllowed = onProductClick
            )
        },
        onRequestProductClick = onRequestProductClick,
        onRetry = viewModel::loadProducts,
        onLoadMore = viewModel::loadMoreProducts,
        onRetryMore = viewModel::retryMoreProducts,
        onRefresh = viewModel::onRefresh,
        modifier = modifier
            .fillMaxSize()
            .background(
                LocalDevicersColors.current.background
            )
    )
}

/**
 * Ensambla las categorías y los productos sugeridos para comenzar una reseña.
 *
 * @param state Estado inmutable con las categorías, productos y filtros visibles.
 * @param onSearchTextChange Acción que solicita actualizar el texto.
 * @param onCategoryChange Acción que solicita actualizar la categoría.
 * @param onProductClick Acción solicitada al elegir un producto.
 * @param onRequestProductClick Acción solicitada cuando el producto no existe.
 * @param modifier Modificador aplicado al contenedor raíz de la pantalla.
 * @param onRefresh Acción solicitada al deslizar hacia abajo sobre el catálogo para recargarlo.
 */
@Composable
fun CreateReviewViewContent(
    state: CreateReviewState,
    onSearchTextChange: (String) -> Unit,
    onCategoryChange: (String) -> Unit,
    onProductClick: (ProductInfo) -> Unit,
    onRequestProductClick: () -> Unit,
    onRetry: () -> Unit,
    onLoadMore: () -> Unit = {},
    onRetryMore: () -> Unit = {},
    modifier: Modifier = Modifier,
    onRefresh: () -> Unit = {}
) {
    val colors = LocalDevicersColors.current

    // Los márgenes porcentuales abarcan búsqueda, filtros, catálogo y solicitud de producto.
    Box(
        modifier = modifier.fillMaxSize(),
        contentAlignment = Alignment.TopCenter
    ) {
        if (!state.isLoading && state.errorMessage != null) {

            Column(
                modifier = Modifier
                    .fillMaxHeight()
                    .fillMaxWidth(state.contentWidthFraction)
                    .padding(horizontal = 32.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center
            ) {

                Text(
                    text = "No se pudieron cargar los productos",
                    color = colors.textPrimary,
                    style = MaterialTheme.typography.titleMedium
                )

                Spacer(
                    modifier = Modifier.height(8.dp)
                )

                Text(
                    text = stringResource(state.errorMessage),
                    color = colors.textSecondary,
                    style = MaterialTheme.typography.bodyMedium
                )

                Spacer(
                    modifier = Modifier.height(20.dp)
                )

                Button(
                    onClick = onRetry
                ) {
                    Text("Reintentar")
                }
            }

            return@Box
        }

        Column(
            modifier = Modifier
                .fillMaxHeight()
                .fillMaxWidth(state.contentWidthFraction)
                .padding(horizontal = if (state.windowSize == AppWindowSize.Compact) 20.dp else 0.dp)
        ) {
            Spacer(modifier = Modifier.height(16.dp))

            SearchBar(
                placeholder = R.string.create_review_search_placeholder,
                backgroundColor = colors.surface,
                showSearchIcon = true,
                text = state.searchText,
                onTextChange = onSearchTextChange
            )

            Spacer(modifier = Modifier.height(16.dp))

            if (state.isLoading) {
                CreateReviewSkeleton(modifier = Modifier.weight(1f))
                return@Column
            }

            CategoryChipRow(
                categories = state.categories,
                selectedCategoryId = state.selectedCategoryId,
                onCategoryChange = onCategoryChange
            )

            Spacer(modifier = Modifier.height(11.dp))

            // La búsqueda y los filtros quedan fijos; el gesto de recarga solo actúa sobre el catálogo.
            DevicersPullToRefresh(
                isRefreshing = state.isRefreshing,
                onRefresh = onRefresh,
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
            ) {
                LazyColumn(
                    modifier = Modifier.fillMaxSize()
                ) {
                    item {
                        Spacer(modifier = Modifier.height(12.dp))
                        ProductMissingCard(
                            onRequestClick = onRequestProductClick
                        )
                        Spacer(modifier = Modifier.height(22.dp))
                        Text(
                            text = stringResource(R.string.create_review_suggested),
                            color = colors.textPrimary,
                            style = SearchHeadingText
                        )
                        Spacer(modifier = Modifier.height(16.dp))
                        HorizontalDivider(
                            modifier = Modifier.fillMaxWidth(),
                            thickness = 3.dp,
                            color = colors.border
                        )
                        Spacer(modifier = Modifier.height(12.dp))
                    }

                    if (state.filteredProducts.isEmpty() && !state.isLoadingMore) {
                        item {
                            Text(
                                text = stringResource(
                                    R.string.create_review_empty_results
                                ).trim(),
                                modifier = Modifier.padding(vertical = 16.dp),
                                color = colors.textSecondary,
                                style = androidx.compose.material3.MaterialTheme.typography.bodyMedium
                            )
                        }
                    } else {
                        itemsIndexed(
                            items = state.filteredProducts,
                            key = {
                                _,
                                product -> product.id }
                        ) {
                            index,
                            product ->

                            ProductReviewItem(
                                product = product,
                                enabled = state.checkingProductId == null,
                                errorResId = state.reviewCheckErrorResId.takeIf {
                                    state.reviewCheckErrorProductId == product.id
                                },
                                onRateClick = {
                                    onProductClick(product)
                                }
                            )

                            if (index < state.filteredProducts.lastIndex) {
                                HorizontalDivider(
                                    modifier = Modifier.fillMaxWidth(),
                                    thickness = 1.dp,
                                    color = colors.border
                                )
                            }
                        }
                    }

                    if (state.hasMoreProducts || state.isLoadingMore || state.loadMoreError != null) {
                        item(key = "more_products") {
                            if (state.hasMoreProducts && !state.isLoadingMore && state.loadMoreError == null) {
                                LaunchedEffect(state.filteredProducts.size) { onLoadMore() }
                            }
                            Box(
                                modifier = Modifier.fillMaxWidth().padding(vertical = 16.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                if (state.isLoadingMore) {
                                    CircularProgressIndicator(color = colors.primaryText)
                                } else if (state.loadMoreError != null) {
                                    TextButton(onClick = onRetryMore) {
                                        Text(text = stringResource(R.string.home_feed_retry))
                                    }
                                }
                            }
                        }
                    }

                    item {
                        Spacer(modifier = Modifier.height(120.dp))
                    }
                }
            }
        }
    }
}
