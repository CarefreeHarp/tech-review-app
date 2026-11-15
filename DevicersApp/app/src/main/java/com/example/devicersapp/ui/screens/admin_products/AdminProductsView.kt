package com.example.devicersapp.ui.screens.admin_products

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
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
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import com.example.devicersapp.R
import com.example.devicersapp.ui.models.ProductInfo
import com.example.devicersapp.ui.screens.admin_products.components.AdminProductCard
import com.example.devicersapp.ui.theme.DevicersAppTheme
import com.example.devicersapp.ui.theme.LocalDevicersColors
import com.example.devicersapp.ui.utils.admin.AdminListSkeleton
import com.example.devicersapp.ui.utils.navigation.SearchBar
import com.example.devicersapp.ui.utils.navigation.TopBarStyle
import com.example.devicersapp.ui.utils.profile.ProfileLoadStatus
import com.example.devicersapp.ui.utils.scaffold.DevicersScaffold

/**
 * Renderiza la gestión del catálogo y conecta sus eventos con el estado del ViewModel.
 *
 * @param onEditProduct Acción solicitada al editar un producto; recibe su identificador.
 * @param modifier Modificador aplicado a la pantalla.
 * @param viewModel Estado y acciones del catálogo, creado por la navegación.
 */
@Composable
fun AdminProductsView(
    onEditProduct: (Int) -> Unit = {},
    modifier: Modifier = Modifier,
    viewModel: AdminProductsViewModel
) {
    val uiState by viewModel.uiState.collectAsState()
    val windowWidth = with(LocalDensity.current) {
        LocalWindowInfo.current.containerSize.width.toDp()
    }
    LaunchedEffect(windowWidth) {
        viewModel.onWindowWidthChanged(windowWidth)
    }
    // Al volver del formulario el catálogo debe reflejar el producto recién editado.
    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) {
        viewModel.loadProducts()
    }

    AdminProductsViewContent(
        state = uiState,
        onQueryChange = viewModel::onQueryChange,
        onEditProduct = onEditProduct,
        onToggleActive = viewModel::onToggleActive,
        onRetry = viewModel::loadProducts,
        modifier = modifier
            .fillMaxSize()
            .background(LocalDevicersColors.current.background)
    )
}

/**
 * Ensambla el buscador y la lista de productos, o la carga y el error cuando corresponde.
 *
 * @param state Estado completo del catálogo.
 * @param onQueryChange Acción solicitada al cambiar el texto del buscador.
 * @param onEditProduct Acción solicitada al editar un producto.
 * @param onToggleActive Acción solicitada al desactivar o reactivar un producto.
 * @param onRetry Acción solicitada al reintentar una carga fallida.
 * @param modifier Modificador aplicado al contenido.
 */
@Composable
fun AdminProductsViewContent(
    state: AdminProductsState,
    onQueryChange: (String) -> Unit,
    onEditProduct: (Int) -> Unit,
    onToggleActive: (Int) -> Unit,
    onRetry: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = LocalDevicersColors.current

    // Mantiene los mismos márgenes porcentuales que las demás pantallas en ventanas amplias.
    Box(
        modifier = modifier.fillMaxSize(),
        contentAlignment = Alignment.TopCenter
    ) {
        val contentModifier = Modifier
            .fillMaxHeight()
            .fillMaxWidth(state.contentWidthFraction)

        if (state.loading) {
            AdminListSkeleton(modifier = contentModifier)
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

        LazyColumn(
            modifier = contentModifier.padding(horizontal = 20.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                SearchBar(
                    placeholder = R.string.admin_products_search_placeholder,
                    backgroundColor = colors.surface,
                    showSearchIcon = true,
                    text = state.query,
                    onTextChange = onQueryChange
                )
            }
            state.actionErrorResId?.let { error ->
                item {
                    Text(
                        text = stringResource(error),
                        color = colors.error,
                        style = MaterialTheme.typography.bodyMedium
                    )
                }
            }
            if (state.products.isEmpty()) {
                item {
                    Text(
                        text = stringResource(R.string.admin_products_empty),
                        color = colors.textSecondary,
                        style = MaterialTheme.typography.bodyMedium
                    )
                }
            }
            items(
                state.products,
                key = { it.id }
            ) { product ->
                AdminProductCard(
                    product = product,
                    processing = state.processingProductId == product.id,
                    onEditClick = { onEditProduct(product.id) },
                    onToggleActiveClick = { onToggleActive(product.id) }
                )
            }
            item { Spacer(modifier = Modifier.height(24.dp)) }
        }
    }
}

/** Muestra el catálogo del administrador con un producto activo y otro inactivo. */
@Composable
@Preview(
    showBackground = true,
    heightDp = 900
)
fun AdminProductsViewPreview() {
    fun product(
        id: Int,
        name: String,
        active: Boolean
    ) = ProductInfo(
        id = id,
        categoryId = 1,
        brandId = null,
        name = name,
        model = null,
        description = null,
        imageUrl = null,
        releaseDate = null,
        specifications = null,
        isActive = active,
        createdAt = "2026-11-12T10:00:00Z",
        updatedAt = "2026-11-12T10:00:00Z",
        brandName = "Sony",
        categoryName = "Audio"
    )
    DevicersAppTheme {
        DevicersScaffold(topBarStyle = TopBarStyle.AdminProducts) { innerPadding ->
            AdminProductsViewContent(
                state = AdminProductsState(
                    loading = false,
                    products = listOf(
                        product(1, "WH-1000XM5", true),
                        product(2, "WF-1000XM4", false)
                    )
                ),
                onQueryChange = {},
                onEditProduct = {},
                onToggleActive = {},
                onRetry = {},
                modifier = Modifier.padding(top = innerPadding.calculateTopPadding())
            )
        }
    }
}
