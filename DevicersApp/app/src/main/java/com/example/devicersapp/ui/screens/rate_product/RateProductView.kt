package com.example.devicersapp.ui.screens.rate_product

import com.example.devicersapp.ui.screens.rate_product.components.RateProductSkeleton

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.Column
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.ui.res.stringResource
import com.example.devicersapp.R
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalWindowInfo
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.example.devicersapp.ui.utils.adaptive.AppWindowSize
import com.example.devicersapp.ui.utils.review_form.RateableProductCard
import com.example.devicersapp.ui.utils.review_form.RatingSelector
import com.example.devicersapp.ui.utils.review_form.ReviewForm
import com.example.devicersapp.ui.theme.DevicersAppTheme
import com.example.devicersapp.ui.theme.LocalDevicersColors
import com.example.devicersapp.ui.utils.scaffold.DevicersScaffold
import com.example.devicersapp.ui.utils.navigation.TopBarStyle
import android.Manifest
import android.content.pm.PackageManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.ui.platform.LocalContext
import androidx.core.content.ContextCompat
import com.example.devicersapp.ui.screens.rate_product.components.ShareReviewLocation

/** Renderiza la calificación y solicita la carga del producto que llega por argumento. */
@Composable
fun RateProductView(
    productId: Int? = null,
    onPublishClick: () -> Unit = {},
    onChooseProduct: () -> Unit = {},
    modifier: Modifier = Modifier,
    viewModel: RateProductViewModel
) {
    val uiState by viewModel.uiState.collectAsState()
    val windowWidth = with(LocalDensity.current) {
        LocalWindowInfo.current.containerSize.width.toDp()
    }
    LaunchedEffect(windowWidth) {
        viewModel.onWindowWidthChanged(windowWidth)
    }
    val context = LocalContext.current
    // El switch solo se activa cuando Android concede ubicación precisa o aproximada.
    val locationPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestMultiplePermissions()
    ) { permissions ->
        viewModel.onShareLocationChange(
            permissions[Manifest.permission.ACCESS_FINE_LOCATION] == true ||
                permissions[Manifest.permission.ACCESS_COARSE_LOCATION] == true
        )
    }

    LaunchedEffect(productId) {
        viewModel.loadProduct(productId)
    }

    LaunchedEffect(uiState.published) { if (uiState.published) onPublishClick() }
    RateProductViewContent(
        state = uiState,
        onChooseProduct = onChooseProduct,
        onRetry = { viewModel.loadProduct(productId) },
        onRatingChange = viewModel::onRatingChange,
        onTitleChange = viewModel::onTitleChange,
        onExperienceChange = viewModel::onExperienceChange,
        onAdvantageChange = viewModel::onAdvantageChange,
        onDisadvantageChange = viewModel::onDisadvantageChange,
        onChangeProduct = viewModel::onChangeProduct,
        onShareLocationChange = { enabled ->
            // Apagar no necesita permiso; al encender, solo se pregunta si todavía no existe.
            val granted = listOf(
                Manifest.permission.ACCESS_FINE_LOCATION,
                Manifest.permission.ACCESS_COARSE_LOCATION
            ).any { permission ->
                ContextCompat.checkSelfPermission(context, permission) == PackageManager.PERMISSION_GRANTED
            }
            if (!enabled || granted) {
                viewModel.onShareLocationChange(enabled)
            } else {
                locationPermissionLauncher.launch(
                    arrayOf(
                        Manifest.permission.ACCESS_FINE_LOCATION,
                        Manifest.permission.ACCESS_COARSE_LOCATION
                    )
                )
            }
        },
        onPublishClick = viewModel::publish,
        onImproveClick = if (viewModel.canImproveWriting) viewModel::improveWriting else null,
        onUndoImproveClick = viewModel::undoImproveWriting,
        modifier = modifier
            .fillMaxSize()
            .background(LocalDevicersColors.current.background)
    )
}

/**
 * Ensambla los componentes presentacionales de la pantalla de calificación.
 *
 * @param state Estado inmutable que describe el producto y el formulario de la reseña.
 * @param onChooseProduct Acción para elegir un producto cuando no hay datos disponibles.
 * @param onRetry Acción para reintentar la carga del producto.
 * @param onRatingChange Acción al seleccionar una calificación.
 * @param onTitleChange Acción al cambiar el título.
 * @param onExperienceChange Acción al cambiar la experiencia.
 * @param onAdvantageChange Acción al cambiar la ventaja.
 * @param onDisadvantageChange Acción al cambiar la desventaja.
 * @param onChangeProduct Acción para cambiar de producto.
 * @param onPublishClick Acción para publicar la calificación.
 * @param onImproveClick Mejora la redacción con IA; nulo si no hay clave de Gemini.
 * @param onUndoImproveClick Devuelve el texto anterior a la mejora.
 * @param modifier Modificador aplicado a la lista raíz.
 */
@Composable
fun RateProductViewContent(
    state: RateProductState,
    onChooseProduct: () -> Unit = {},
    onRetry: () -> Unit = {},
    onRatingChange: (Int) -> Unit,
    onTitleChange: (String) -> Unit,
    onExperienceChange: (String) -> Unit,
    onAdvantageChange: (String) -> Unit,
    onDisadvantageChange: (String) -> Unit,
    onChangeProduct: () -> Unit,
    onPublishClick: () -> Unit,
    onShareLocationChange: (Boolean) -> Unit = {},
    onImproveClick: (() -> Unit)? = null,
    onUndoImproveClick: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    // El mismo ancho centrado se aplica al formulario, la carga y los errores.
    Box(
        modifier = modifier.fillMaxSize(),
        contentAlignment = Alignment.TopCenter
    ) {
        val contentModifier = Modifier
            .fillMaxHeight()
            .fillMaxWidth(state.contentWidthFraction)
        // El guardado conserva el formulario visible; la silueta corresponde a la carga del producto.
        if (state.loading) {
            RateProductSkeleton(
                modifier = contentModifier,
                state = state
            )
            return@Box
        }
        if (state.product == null) {
            Column(modifier = contentModifier.padding(20.dp)) {
                state.error?.let {
                    Text(
                        stringResource(it),
                        color = LocalDevicersColors.current.error
                    )
                }
                TextButton(onClick = onChooseProduct) { Text(stringResource(R.string.rate_product_choose_product)) }
                TextButton(onClick = onRetry) { Text(stringResource(R.string.home_feed_retry)) }
            }
            return@Box
        }
        // La calificación solo se puede mostrar cuando el ViewModel ya resolvió el producto.
        val product = state.product
        val listState = rememberLazyListState()

        // Los errores generales se muestran al inicio del formulario. El rechazo por lenguaje
        // ofensivo permanece abajo, encima del botón, sin desplazar la lista hacia el título.
        LaunchedEffect(state.error) {
            if (state.error != null && state.error != R.string.review_offensive_content_error) {
                listState.animateScrollToItem(FORM_ITEM_INDEX)
            }
        }

        LazyColumn(
            modifier = contentModifier
                .padding(horizontal = if (state.windowSize == AppWindowSize.Compact) 20.dp else 0.dp),
            state = listState
        ) {

            item {
                Spacer(modifier = Modifier.height(20.dp))
            }

            item {
                RateableProductCard(
                    product = product,
                    onChangeProduct = { if (!state.saving) onChangeProduct() }
                )

                Spacer(modifier = Modifier.height(24.dp))
            }

            item {
                RatingSelector(
                    rating = state.rating,
                    onRatingChange = onRatingChange,
                    enabled = !state.saving
                )

                Spacer(modifier = Modifier.height(28.dp))
            }

            item {
                ShareReviewLocation(
                    checked = state.shareLocation,
                    enabled = !state.saving,
                    onCheckedChange = onShareLocationChange
                )
                state.error?.takeUnless { it == R.string.review_offensive_content_error }?.let {
                    Text(
                        stringResource(it),
                        color = LocalDevicersColors.current.error
                    )
                    Spacer(modifier = Modifier.height(12.dp))
                }
                ReviewForm(
                    title = state.title,
                    onTitleChange = onTitleChange,

                    experience = state.experience,
                    onExperienceChange = onExperienceChange,

                    advantage = state.advantage,
                    onAdvantageChange = onAdvantageChange,

                    disadvantage = state.disadvantage,
                    onDisadvantageChange = onDisadvantageChange,

                    onPublishClick = onPublishClick,
                    enabled = !state.saving && !state.improving,
                    onImproveClick = onImproveClick,
                    improving = state.improving,
                    onUndoImproveClick = onUndoImproveClick.takeIf { state.textBeforeImprovement != null },
                    submissionErrorResId = state.error?.takeIf {
                        it == R.string.review_offensive_content_error
                    }
                )

                Spacer(modifier = Modifier.height(32.dp))
            }
        }
    }
}

/** Posición del bloque de la reseña en la lista: espacio, producto, calificación y formulario. */
private const val FORM_ITEM_INDEX = 3

/** Muestra la calificación de producto en tema claro. */
@Composable
@Preview(
    showBackground = true,
    heightDp = 1100
)
fun RateProductViewPreview() {
    DevicersAppTheme(darkTheme = false) {
        DevicersScaffold(topBarStyle = TopBarStyle.RateProduct) { innerPadding ->
            RateProductViewContent(
                state = RateProductState(
                    product = com.example.devicersapp.ui.models.ProductContent(
                        R.string.product_title,
                        R.string.product_brand_label,
                        R.drawable.no_pfp_icon,
                        R.string.review_product_image
                    )
                ),
                onRatingChange = {},
                onTitleChange = {},
                onExperienceChange = {},
                onAdvantageChange = {},
                onDisadvantageChange = {},
                onChangeProduct = {},
                onPublishClick = {},
                modifier = Modifier
                    .padding(top = innerPadding.calculateTopPadding())
                    .fillMaxSize()
                    .background(LocalDevicersColors.current.background)
            )
        }
    }
}

/** Muestra la calificación de producto en tema oscuro. */
@Composable
@Preview(
    showBackground = true,
    heightDp = 1100
)
fun RateProductViewDarkPreview() {
    DevicersAppTheme(darkTheme = true) {
        DevicersScaffold(topBarStyle = TopBarStyle.RateProduct) { innerPadding ->
            RateProductViewContent(
                state = RateProductState(
                    product = com.example.devicersapp.ui.models.ProductContent(
                        R.string.product_title,
                        R.string.product_brand_label,
                        R.drawable.no_pfp_icon,
                        R.string.review_product_image
                    )
                ),
                onRatingChange = {},
                onTitleChange = {},
                onExperienceChange = {},
                onAdvantageChange = {},
                onDisadvantageChange = {},
                onChangeProduct = {},
                onPublishClick = {},
                modifier = Modifier
                    .padding(top = innerPadding.calculateTopPadding())
                    .fillMaxSize()
                    .background(LocalDevicersColors.current.background)
            )
        }
    }
}
