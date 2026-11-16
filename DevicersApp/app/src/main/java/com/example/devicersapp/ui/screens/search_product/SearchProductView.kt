package com.example.devicersapp.ui.screens.search_product

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalWindowInfo
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.example.devicersapp.R
import com.example.devicersapp.ui.screens.search_product.components.AssistantButton
import com.example.devicersapp.ui.screens.search_product.components.SearchProductFilterPanel
import com.example.devicersapp.ui.theme.DevicersAppTheme
import com.example.devicersapp.ui.theme.LocalDevicersColors
import com.example.devicersapp.ui.theme.ScreenTitleText
import com.example.devicersapp.ui.utils.adaptive.AppWindowSize
import com.example.devicersapp.ui.utils.search.ReleaseDateComparison
import com.example.devicersapp.ui.utils.navigation.SearchBar
import com.example.devicersapp.ui.utils.scaffold.DevicersScaffold
import com.example.devicersapp.ui.utils.search.SearchEntityToggle

/** Renderiza la búsqueda de productos y conecta sus eventos con el estado del ViewModel. */
@Composable
fun SearchProductView(
    onApplyFilters: (SearchProductState) -> Unit = {},
    onUsersClick: () -> Unit = {},
    onProductsClick: () -> Unit = {},
    onAssistantClick: () -> Unit = {},
    modifier: Modifier = Modifier,
    viewModel: SearchProductViewModel
) {
    val uiState by viewModel.uiState.collectAsState()
    val windowWidth = with(LocalDensity.current) {
        LocalWindowInfo.current.containerSize.width.toDp()
    }
    LaunchedEffect(windowWidth) {
        viewModel.onWindowWidthChanged(windowWidth)
    }

    SearchProductViewContent(
        state = uiState,
        onSearchTextChange = viewModel::onSearchTextChange,
        onBrandChange = viewModel::onBrandChange,
        onProductNameChange = viewModel::onProductNameChange,
        onLaunchDateChange = viewModel::onLaunchDateChange,
        onReleaseDateComparisonChange = viewModel::onReleaseDateComparisonChange,
        onOpenLaunchDatePicker = viewModel::openLaunchDatePicker,
        onCloseLaunchDatePicker = viewModel::closeLaunchDatePicker,
        onCategorySelected = viewModel::onCategorySelected,
        onRatingChange = viewModel::onRatingChange,
        onSortChange = viewModel::onSortChange,
        onClearFilters = viewModel::onClearFilters,
        onApplyFilters = onApplyFilters,
        onUsersClick = onUsersClick,
        onProductsClick = onProductsClick,
        onAssistantClick = onAssistantClick,
        modifier = modifier
            .fillMaxSize()
            .background(
                LocalDevicersColors.current.background
            )
    )
}

/**
 * Reúne el título, la búsqueda general y la tarjeta de filtros de productos.
 *
 * @param state Estado inmutable que describe la consulta y los filtros activos.
 * @param onSearchTextChange Acción que solicita actualizar la búsqueda general.
 * @param onBrandChange Acción que solicita actualizar la marca.
 * @param onProductNameChange Acción que solicita actualizar el nombre del producto.
 * @param onLaunchDateChange Acción que solicita actualizar la fecha de lanzamiento.
 * @param onReleaseDateComparisonChange Acción que cambia la comparación de la fecha.
 * @param onOpenLaunchDatePicker Acción que abre el calendario.
 * @param onCloseLaunchDatePicker Acción que cierra el calendario.
 * @param onCategorySelected Acción que solicita cambiar la categoría.
 * @param onRatingChange Acción que solicita cambiar la calificación mínima.
 * @param onSortChange Acción que solicita cambiar el orden.
 * @param onClearFilters Acción que solicita restablecer los filtros.
 * @param onApplyFilters Acción que solicita aplicar los filtros.
 * @param onUsersClick Acción que solicita mostrar la búsqueda de usuarios.
 * @param onProductsClick Acción que solicita mostrar la búsqueda de productos.
 * @param onAssistantClick Acción que abre el asistente de productos con IA.
 * @param modifier Permite modificar el diseño externo del contenido.
 */
@Composable
fun SearchProductViewContent(
    state: SearchProductState,
    onSearchTextChange: (String) -> Unit,
    onBrandChange: (String) -> Unit,
    onProductNameChange: (String) -> Unit,
    onLaunchDateChange: (String) -> Unit,
    onReleaseDateComparisonChange: (ReleaseDateComparison) -> Unit,
    onOpenLaunchDatePicker: () -> Unit,
    onCloseLaunchDatePicker: () -> Unit,
    onCategorySelected: (String) -> Unit,
    onRatingChange: (Float) -> Unit,
    onSortChange: (String) -> Unit,
    onClearFilters: () -> Unit,
    onApplyFilters: (SearchProductState) -> Unit,
    onUsersClick: () -> Unit,
    onProductsClick: () -> Unit,
    modifier: Modifier = Modifier,
    onAssistantClick: () -> Unit = {}
) {
    // El formulario completo puede superar pantallas pequeñas, por eso se desplaza como una unidad.
    Box(
        modifier = modifier.fillMaxSize(),
        contentAlignment = Alignment.TopCenter
    ) {
        Column(
            modifier = Modifier
                .fillMaxHeight()
                .fillMaxWidth(state.contentWidthFraction)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = if (state.windowSize == AppWindowSize.Compact) 20.dp else 0.dp)
        ) {
            Spacer(modifier = Modifier.height(24.dp))

            Text(
                text = stringResource(R.string.search_product_title),
                modifier = Modifier.fillMaxWidth(),
                color = LocalDevicersColors.current.textPrimary,
                style = ScreenTitleText
            )

            Spacer(modifier = Modifier.height(20.dp))

            SearchBar(
                placeholder = R.string.search_product_placeholder,
                backgroundColor = LocalDevicersColors.current.surface,
                showSearchIcon = true,
                text = state.searchText,
                onTextChange = onSearchTextChange
            )

            Spacer(modifier = Modifier.height(16.dp))
            SearchEntityToggle(
                isUsersSelected = false,
                onUsersClick = onUsersClick,
                onProductsClick = onProductsClick
            )

            Spacer(modifier = Modifier.height(16.dp))

            SearchProductFilterPanel(
                brand = state.brand,
                onBrandChange = onBrandChange,

                productName = state.productName,
                onProductNameChange = onProductNameChange,

                launchDate = state.launchDate,
                onLaunchDateChange = onLaunchDateChange,
                releaseDateComparison = state.releaseDateComparison,
                onReleaseDateComparisonChange = onReleaseDateComparisonChange,
                showLaunchDatePicker = state.showLaunchDatePicker,
                onOpenLaunchDatePicker = onOpenLaunchDatePicker,
                onCloseLaunchDatePicker = onCloseLaunchDatePicker,

                isLaunchDateValid = state.isLaunchDateValid,
                showLaunchDateError = state.showLaunchDateError,

                selectedCategory = state.selectedCategory,
                onCategorySelected = onCategorySelected,

                minimumRating = state.minimumRating,
                onRatingChange = onRatingChange,

                sortBy = state.sortBy,
                onSortChange = onSortChange,

                onClearFilters = onClearFilters,

                onApplyFilters = {
                    onApplyFilters(state)
                }
            )

            // Deja aire para que la barra flotante no tape el botón de aplicar.
            Spacer(modifier = Modifier.height(120.dp))
        }

        // El asistente con IA queda encima de la barra de navegación, como el chat del producto.
        AssistantButton(
            onClick = onAssistantClick,
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(end = 20.dp, bottom = 122.dp)
        )
    }
}

/** Muestra la búsqueda de productos en tema claro. */
@Composable
@Preview(
    showBackground = true,
    heightDp = 1000
)
fun SearchProductViewPreview() {
    DevicersAppTheme(darkTheme = false) {
        DevicersScaffold(
            selectedItem = "search",
            showBottomBar = true
        ) { innerPadding ->
            SearchProductViewContent(
                state = SearchProductState(),
                onSearchTextChange = {},
                onBrandChange = {},
                onProductNameChange = {},
                onLaunchDateChange = {},
                onReleaseDateComparisonChange = {},
                onOpenLaunchDatePicker = {},
                onCloseLaunchDatePicker = {},
                onCategorySelected = {},
                onRatingChange = {},
                onSortChange = {},
                onClearFilters = {},
                onApplyFilters = {},
                onUsersClick = {},
                onProductsClick = {},
                modifier = Modifier
                    .padding(top = innerPadding.calculateTopPadding())
                    .fillMaxSize()
                    .background(LocalDevicersColors.current.background)
            )
        }
    }
}

/** Muestra la búsqueda de productos en tema oscuro. */
@Composable
@Preview(
    showBackground = true,
    heightDp = 1000
)
fun SearchProductViewDarkPreview() {
    DevicersAppTheme(darkTheme = true) {
        DevicersScaffold(
            selectedItem = "search",
            showBottomBar = true
        ) { innerPadding ->
            SearchProductViewContent(
                state = SearchProductState(),
                onSearchTextChange = {},
                onBrandChange = {},
                onProductNameChange = {},
                onLaunchDateChange = {},
                onReleaseDateComparisonChange = {},
                onOpenLaunchDatePicker = {},
                onCloseLaunchDatePicker = {},
                onCategorySelected = {},
                onRatingChange = {},
                onSortChange = {},
                onClearFilters = {},
                onApplyFilters = {},
                onUsersClick = {},
                onProductsClick = {},
                modifier = Modifier
                    .padding(top = innerPadding.calculateTopPadding())
                    .fillMaxSize()
                    .background(LocalDevicersColors.current.background)
            )
        }
    }
}
