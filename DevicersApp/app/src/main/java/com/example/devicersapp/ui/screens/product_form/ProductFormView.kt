package com.example.devicersapp.ui.screens.product_form

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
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
import com.example.devicersapp.R
import com.example.devicersapp.ui.models.CategoryInfo
import com.example.devicersapp.ui.screens.product_form.components.ProductCategorySelector
import com.example.devicersapp.ui.theme.DevicersAppTheme
import com.example.devicersapp.ui.theme.LocalDevicersColors
import com.example.devicersapp.ui.theme.SearchControlText
import com.example.devicersapp.ui.utils.adaptive.AppWindowSize
import com.example.devicersapp.ui.utils.admin.AdminListSkeleton
import com.example.devicersapp.ui.utils.images.localImageResIdFor
import com.example.devicersapp.ui.utils.navigation.SearchBar
import com.example.devicersapp.ui.utils.navigation.TopBarStyle
import com.example.devicersapp.ui.utils.product.ProductPhotoUploader
import com.example.devicersapp.ui.utils.profile.ProfileLoadStatus
import com.example.devicersapp.ui.utils.review_form.ReviewInputField
import com.example.devicersapp.ui.utils.scaffold.DevicersScaffold
import com.example.devicersapp.ui.utils.search.FilterLabel
import com.example.devicersapp.ui.utils.search.LaunchDateField

/**
 * Renderiza el formulario de producto del administrador y conecta sus eventos con el ViewModel.
 *
 * También registra el selector de fotos del sistema, porque necesita el ciclo de vida de la pantalla.
 *
 * @param productId Producto que se edita, o 0 si se crea uno nuevo.
 * @param requestId Solicitud cuyos datos se precargan, o null si no se parte de una.
 * @param onSaved Acción solicitada cuando el producto se guardó correctamente.
 * @param modifier Modificador aplicado a la pantalla.
 * @param viewModel Estado y acciones del formulario, creado por la navegación.
 */
@Composable
fun ProductFormView(
    productId: Int,
    requestId: String?,
    onSaved: () -> Unit = {},
    modifier: Modifier = Modifier,
    viewModel: ProductFormViewModel
) {
    val uiState by viewModel.uiState.collectAsState()
    val windowWidth = with(LocalDensity.current) {
        LocalWindowInfo.current.containerSize.width.toDp()
    }
    LaunchedEffect(windowWidth) {
        viewModel.onWindowWidthChanged(windowWidth)
    }
    // La carga depende de los argumentos de navegación, por eso se solicita desde la vista.
    LaunchedEffect(productId, requestId) {
        viewModel.load(productId, requestId)
    }
    // El selector de fotos del sistema no requiere permisos de almacenamiento y devuelve null si se cancela.
    val picker = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { photo ->
        viewModel.onPhotoSelected(photo)
    }

    ProductFormViewContent(
        state = uiState,
        onNameChange = viewModel::onNameChange,
        onBrandChange = viewModel::onBrandChange,
        onModelChange = viewModel::onModelChange,
        onDescriptionChange = viewModel::onDescriptionChange,
        onReleaseDateChange = viewModel::onReleaseDateChange,
        onCategorySelected = viewModel::onCategorySelected,
        onUploadPhoto = {
            picker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
        },
        onRemovePhoto = viewModel::onPhotoRemoved,
        onSave = { viewModel.save(onSaved) },
        onRetry = { viewModel.load(productId, requestId) },
        modifier = modifier
            .fillMaxSize()
            .background(LocalDevicersColors.current.background)
    )
}

/**
 * Ensambla los campos del producto, el selector de categoría, la foto y la acción de guardar.
 *
 * @param state Estado completo del borrador y sus validaciones.
 * @param onNameChange Acción solicitada al cambiar el nombre.
 * @param onBrandChange Acción solicitada al cambiar la marca.
 * @param onModelChange Acción solicitada al cambiar el modelo.
 * @param onDescriptionChange Acción solicitada al cambiar la descripción.
 * @param onReleaseDateChange Acción solicitada al cambiar la fecha de lanzamiento.
 * @param onCategorySelected Acción solicitada al elegir una categoría.
 * @param onUploadPhoto Acción solicitada al elegir o cambiar la foto.
 * @param onRemovePhoto Acción solicitada al quitar la foto.
 * @param onSave Acción solicitada al guardar el producto.
 * @param onRetry Acción solicitada al reintentar una carga fallida.
 * @param modifier Modificador aplicado al contenido.
 */
@Composable
fun ProductFormViewContent(
    state: ProductFormState,
    onNameChange: (String) -> Unit,
    onBrandChange: (String) -> Unit,
    onModelChange: (String) -> Unit,
    onDescriptionChange: (String) -> Unit,
    onReleaseDateChange: (String) -> Unit,
    onCategorySelected: (Int) -> Unit,
    onUploadPhoto: () -> Unit,
    onRemovePhoto: () -> Unit,
    onSave: () -> Unit,
    onRetry: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = LocalDevicersColors.current

    // Mantiene los mismos márgenes porcentuales que los demás formularios en ventanas amplias.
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
        if (!state.loaded) {
            ProfileLoadStatus(
                state.loadErrorResId,
                onRetry,
                contentModifier
            )
            return@Box
        }

        // El contenido es un formulario fijo, no una colección repetida, así que basta un contenedor desplazable.
        Column(
            modifier = contentModifier
                .verticalScroll(rememberScrollState())
                .padding(horizontal = if (state.windowSize == AppWindowSize.Compact) 20.dp else 0.dp)
        ) {
            Spacer(modifier = Modifier.height(16.dp))
            FilterLabel(
                R.string.request_product_name,
                color = colors.textPrimary
            )
            Spacer(modifier = Modifier.height(7.dp))
            SearchBar(
                placeholder = R.string.request_product_name_placeholder,
                backgroundColor = colors.surface,
                showSearchIcon = false,
                text = state.name,
                onTextChange = onNameChange
            )

            Spacer(modifier = Modifier.height(18.dp))
            FilterLabel(
                R.string.request_product_brand,
                color = colors.textPrimary
            )
            Spacer(modifier = Modifier.height(7.dp))
            SearchBar(
                placeholder = R.string.request_product_brand_placeholder,
                backgroundColor = colors.surface,
                showSearchIcon = false,
                text = state.brand,
                onTextChange = onBrandChange
            )

            Spacer(modifier = Modifier.height(18.dp))
            FilterLabel(
                R.string.product_form_model,
                color = colors.textPrimary
            )
            Spacer(modifier = Modifier.height(7.dp))
            SearchBar(
                placeholder = R.string.product_form_model_placeholder,
                backgroundColor = colors.surface,
                showSearchIcon = false,
                text = state.model,
                onTextChange = onModelChange
            )

            Spacer(modifier = Modifier.height(18.dp))
            FilterLabel(
                R.string.product_form_description,
                color = colors.textPrimary
            )
            Spacer(modifier = Modifier.height(7.dp))
            ReviewInputField(
                value = state.description,
                onValueChange = onDescriptionChange,
                placeholder = stringResource(R.string.product_form_description_placeholder),
                singleLine = false,
                minLines = 3,
                enabled = !state.saving
            )

            Spacer(modifier = Modifier.height(18.dp))
            FilterLabel(
                R.string.request_product_category,
                color = colors.textPrimary
            )
            // Al aprobar una solicitud se recuerda lo que escribió el usuario, aunque haya que elegir otra categoría.
            if (state.suggestedCategory.isNotBlank()) {
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = stringResource(R.string.product_form_category_suggested, state.suggestedCategory),
                    color = colors.textSecondary,
                    style = SearchControlText
                )
            }
            Spacer(modifier = Modifier.height(7.dp))
            ProductCategorySelector(
                categories = state.categories,
                selectedCategoryId = state.selectedCategoryId,
                onCategorySelected = onCategorySelected
            )

            Spacer(modifier = Modifier.height(18.dp))
            FilterLabel(
                R.string.launch_date,
                color = colors.textPrimary
            )
            Spacer(modifier = Modifier.height(7.dp))
            LaunchDateField(
                launchDate = state.releaseDate,
                placeholder = R.string.launch_date_placeholder,
                onLaunchDateChange = onReleaseDateChange
            )
            if (state.showReleaseDateError) {
                Text(
                    text = stringResource(R.string.launch_date_invalid),
                    modifier = Modifier.padding(top = 4.dp),
                    color = colors.error,
                    style = SearchControlText
                )
            }

            Spacer(modifier = Modifier.height(18.dp))
            FilterLabel(
                R.string.request_product_photo,
                color = colors.textPrimary
            )
            Spacer(modifier = Modifier.height(7.dp))
            // Prioridad: la foto recién elegida, luego un drawable local por nombre y por último la URL remota.
            ProductPhotoUploader(
                imageModel = state.selectedPhoto ?: localImageResIdFor(state.imageUrl) ?: state.imageUrl,
                onUploadClick = onUploadPhoto,
                onRemoveClick = onRemovePhoto,
                enabled = !state.saving
            )

            state.saveErrorResId?.let { error ->
                Spacer(modifier = Modifier.height(12.dp))
                Text(
                    text = stringResource(error),
                    color = colors.error,
                    style = MaterialTheme.typography.bodyMedium
                )
            }

            Spacer(modifier = Modifier.height(26.dp))
            Button(
                onClick = onSave,
                enabled = state.canSave,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp),
                shape = RoundedCornerShape(12.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = colors.primary,
                    contentColor = colors.textOnPrimary,
                    disabledContainerColor = colors.border,
                    disabledContentColor = colors.textSecondary
                )
            ) {
                Text(
                    text = stringResource(
                        if (state.saving) R.string.product_form_saving else R.string.product_form_save
                    ),
                    style = MaterialTheme.typography.labelLarge
                )
            }
            Spacer(modifier = Modifier.height(40.dp))
        }
    }
}

/** Muestra el formulario de producto con un borrador de ejemplo. */
@Composable
@Preview(
    showBackground = true,
    heightDp = 1300
)
fun ProductFormViewPreview() {
    DevicersAppTheme {
        DevicersScaffold(topBarStyle = TopBarStyle.ProductForm) { innerPadding ->
            ProductFormViewContent(
                state = ProductFormState(
                    loading = false,
                    loaded = true,
                    name = "WH-1000XM5",
                    brand = "Sony",
                    suggestedCategory = "Audio",
                    categories = listOf(
                        CategoryInfo(1, null, "Audio", null),
                        CategoryInfo(2, null, "Celulares", null)
                    ),
                    selectedCategoryId = 1,
                    canSave = true
                ),
                onNameChange = {},
                onBrandChange = {},
                onModelChange = {},
                onDescriptionChange = {},
                onReleaseDateChange = {},
                onCategorySelected = {},
                onUploadPhoto = {},
                onRemovePhoto = {},
                onSave = {},
                onRetry = {},
                modifier = Modifier.padding(top = innerPadding.calculateTopPadding())
            )
        }
    }
}
