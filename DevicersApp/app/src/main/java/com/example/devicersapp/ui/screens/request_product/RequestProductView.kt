package com.example.devicersapp.ui.screens.request_product

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.example.devicersapp.R
import com.example.devicersapp.ui.utils.form.errorShake
import com.example.devicersapp.ui.utils.form.FormError
import com.example.devicersapp.ui.theme.DevicersAppTheme
import com.example.devicersapp.ui.theme.LocalDevicersColors
import com.example.devicersapp.ui.theme.SearchControlText
import com.example.devicersapp.ui.utils.adaptive.AppWindowSize
import com.example.devicersapp.ui.utils.navigation.SearchBar
import com.example.devicersapp.ui.utils.scaffold.DevicersScaffold
import com.example.devicersapp.ui.utils.search.ReleaseDatePicker
import com.example.devicersapp.ui.utils.search.FilterLabel
import com.example.devicersapp.ui.utils.navigation.TopBarStyle
import com.example.devicersapp.ui.utils.product.ProductPhotoUploader

/**
 * Renderiza la solicitud de producto y conecta sus eventos con el estado del ViewModel.
 *
 * También registra el selector de fotos del sistema, porque necesita el ciclo de vida de la pantalla.
 */
@Composable
fun RequestProductView(
    onSendRequest: () -> Unit = {},
    modifier: Modifier = Modifier,
    viewModel: RequestProductViewModel
) {
    val uiState by viewModel.uiState.collectAsState()
    val windowWidth = with(LocalDensity.current) {
        LocalWindowInfo.current.containerSize.width.toDp()
    }
    LaunchedEffect(windowWidth) {
        viewModel.onWindowWidthChanged(windowWidth)
    }
    // El selector de fotos del sistema no requiere permisos de almacenamiento y devuelve null si se cancela.
    val picker = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { photo ->
        viewModel.onPhotoSelected(photo)
    }

    RequestProductViewContent(
        state = uiState,
        onProductNameChange = viewModel::onProductNameChange,
        onCategoryChange = viewModel::onCategoryChange,
        onBrandChange = viewModel::onBrandChange,
        onReleaseDateChange = viewModel::onReleaseDateChange,
        onOpenReleaseDatePicker = viewModel::openReleaseDatePicker,
        onCloseReleaseDatePicker = viewModel::closeReleaseDatePicker,
        onUploadPhoto = {
            picker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
        },
        onRemovePhoto = viewModel::onPhotoRemoved,
        onSendRequest = { viewModel.submit(onSendRequest) },
        modifier = modifier
            .fillMaxSize()
            .background(LocalDevicersColors.current.background)
    )
}

/**
 * Ensambla los campos, el área de fotografía y la acción de envío de la solicitud.
 *
 * @param state Estado inmutable que describe el formulario y sus validaciones.
 * @param onProductNameChange Acción que solicita actualizar el nombre.
 * @param onCategoryChange Acción que solicita actualizar la categoría.
 * @param onBrandChange Acción que solicita actualizar la marca.
 * @param onReleaseDateChange Acción que solicita actualizar la fecha de lanzamiento.
 * @param onUploadPhoto Acción solicitada al elegir o cambiar la fotografía.
 * @param onRemovePhoto Acción solicitada al quitar la fotografía elegida.
 * @param onSendRequest Acción solicitada al enviar la solicitud.
 * @param modifier Modificador aplicado al contenido.
 */
@Composable
fun RequestProductViewContent(
    state: RequestProductState,
    onProductNameChange: (String) -> Unit,
    onCategoryChange: (String) -> Unit,
    onBrandChange: (String) -> Unit,
    onReleaseDateChange: (String) -> Unit,
    onOpenReleaseDatePicker: () -> Unit,
    onCloseReleaseDatePicker: () -> Unit,
    onUploadPhoto: () -> Unit,
    onRemovePhoto: () -> Unit,
    onSendRequest: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = LocalDevicersColors.current

    // Mantiene los mismos márgenes porcentuales que acceso y registro en ventanas amplias.
    Box(
        modifier = modifier.fillMaxSize(),
        contentAlignment = Alignment.TopCenter
    ) {
        // El contenido no es una colección repetida, así que basta con un contenedor desplazable.
        Column(
            modifier = Modifier
                .fillMaxHeight()
                .fillMaxWidth(state.contentWidthFraction)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = if (state.windowSize == AppWindowSize.Compact) 20.dp else 0.dp)
        ) {
            Text(
                text = stringResource(R.string.request_product_subtitle).trim(),
                modifier = Modifier.fillMaxWidth(),
                color = colors.textSecondary,
                style = MaterialTheme.typography.bodyMedium
            )

            Spacer(modifier = Modifier.height(22.dp))
            FilterLabel(
                R.string.request_product_name,
                color = colors.textPrimary
            )
            Spacer(modifier = Modifier.height(7.dp))
            SearchBar(
                placeholder = R.string.request_product_name_placeholder,
                backgroundColor = colors.surface,
                showSearchIcon = false,
                text = state.productName,
                onTextChange = onProductNameChange,
                isError = state.showValidationErrors && state.productName.isBlank()
            )

            Spacer(modifier = Modifier.height(18.dp))
            FilterLabel(
                R.string.request_product_category,
                color = colors.textPrimary
            )
            Spacer(modifier = Modifier.height(7.dp))
            SearchBar(
                placeholder = R.string.request_product_category_placeholder,
                backgroundColor = colors.surface,
                showSearchIcon = false,
                text = state.category,
                onTextChange = onCategoryChange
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
                R.string.launch_date,
                color = colors.textPrimary
            )
            Spacer(modifier = Modifier.height(7.dp))
            ReleaseDatePicker(
                launchDate = state.releaseDate,
                showPicker = state.showReleaseDatePicker,
                onOpen = onOpenReleaseDatePicker,
                onDismiss = onCloseReleaseDatePicker,
                onDateChange = onReleaseDateChange,
                isError = state.showValidationErrors && !state.isReleaseDateValid
            )
            val errors = buildList {
                if (state.showValidationErrors && state.productName.isBlank()) add(stringResource(R.string.request_product_name_required))
                if (state.showValidationErrors && !state.isReleaseDateValid) add(stringResource(R.string.launch_date_invalid))
                state.error?.let { add(stringResource(it)) }
            }

            Spacer(modifier = Modifier.height(18.dp))
            FilterLabel(
                R.string.request_product_photo,
                color = colors.textPrimary
            )
            Spacer(modifier = Modifier.height(7.dp))
            // La foto no se puede cambiar mientras se sube junto con la solicitud.
            ProductPhotoUploader(
                imageModel = state.selectedPhoto,
                onUploadClick = onUploadPhoto,
                onRemoveClick = onRemovePhoto,
                enabled = !state.submitting
            )

            if (errors.isNotEmpty()) {
                Spacer(modifier = Modifier.height(18.dp))
                FormError(messages = errors)
            }
            Spacer(modifier = Modifier.height(26.dp))
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .errorShake(errors.isNotEmpty())
                    // Una solicitud sin nombre o con una fecha imposible no se puede enviar.
                    .clickable(
                        enabled = !state.submitting && !state.submitted,
                        onClick = onSendRequest
                    )
                    .height(52.dp)
                    .background(
                        color = if (!state.submitting && !state.submitted) colors.primary else colors.border,
                        shape = RoundedCornerShape(12.dp)
                    ),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = stringResource(if (state.submitting) R.string.discovery_request_sending else R.string.request_product_send),
                    color = if (!state.submitting && !state.submitted) colors.textOnPrimary else colors.textSecondary,
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.Bold
                )
            }

            // Deja aire para que la barra flotante no tape el botón de envío.
            Spacer(modifier = Modifier.height(120.dp))
        }
    }
}

/** Muestra la solicitud de producto en tema claro. */
@Composable
@Preview(
    showBackground = true,
    heightDp = 1100
)
fun RequestProductViewPreview() {
    DevicersAppTheme(darkTheme = false) {
        DevicersScaffold(
            selectedItem = "create",
            showBottomBar = true,
            topBarStyle = TopBarStyle.RequestProduct
        ) { innerPadding ->
            RequestProductViewContent(
                state = RequestProductState(),
                onProductNameChange = {},
                onCategoryChange = {},
                onBrandChange = {},
                onReleaseDateChange = {},
                onOpenReleaseDatePicker = {},
                onCloseReleaseDatePicker = {},
                onUploadPhoto = {},
                onRemovePhoto = {},
                onSendRequest = {},
                modifier = Modifier
                    .padding(top = innerPadding.calculateTopPadding())
                    .fillMaxSize()
                    .background(LocalDevicersColors.current.background)
            )
        }
    }
}

/** Muestra la solicitud de producto en tema oscuro. */
@Composable
@Preview(
    showBackground = true,
    heightDp = 1100
)
fun RequestProductViewDarkPreview() {
    DevicersAppTheme(darkTheme = true) {
        DevicersScaffold(
            selectedItem = "create",
            showBottomBar = true,
            topBarStyle = TopBarStyle.RequestProduct
        ) { innerPadding ->
            RequestProductViewContent(
                state = RequestProductState(),
                onProductNameChange = {},
                onCategoryChange = {},
                onBrandChange = {},
                onReleaseDateChange = {},
                onOpenReleaseDatePicker = {},
                onCloseReleaseDatePicker = {},
                onUploadPhoto = {},
                onRemovePhoto = {},
                onSendRequest = {},
                modifier = Modifier
                    .padding(top = innerPadding.calculateTopPadding())
                    .fillMaxSize()
                    .background(LocalDevicersColors.current.background)
            )
        }
    }
}
