package com.example.devicersapp.ui.screens.admin_panel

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
import com.example.devicersapp.ui.models.Holiday
import com.example.devicersapp.ui.models.ProductRequestInfo
import com.example.devicersapp.ui.screens.admin_panel.components.AdminPanelActions
import com.example.devicersapp.ui.screens.admin_panel.components.AdminRequestCard
import com.example.devicersapp.ui.screens.admin_panel.components.CelebrationPreviewDialog
import com.example.devicersapp.ui.screens.admin_panel.components.CelebrationPreviewEntry
import com.example.devicersapp.ui.theme.DevicersAppTheme
import com.example.devicersapp.ui.theme.LocalDevicersColors
import com.example.devicersapp.ui.utils.admin.AdminListSkeleton
import com.example.devicersapp.ui.utils.navigation.TopBarStyle
import com.example.devicersapp.ui.utils.profile.ProfileLoadStatus
import com.example.devicersapp.ui.utils.scaffold.DevicersScaffold

/**
 * Renderiza el panel de administración y conecta sus eventos con el estado del ViewModel.
 *
 * @param onAddProductClick Acción solicitada al agregar un producto nuevo.
 * @param onManageProductsClick Acción solicitada al gestionar el catálogo.
 * @param onApproveRequest Acción solicitada al aprobar una solicitud; recibe su identificador.
 * @param modifier Modificador aplicado a la pantalla.
 * @param viewModel Estado y acciones de la bandeja, creado por la navegación.
 */
@Composable
fun AdminPanelView(
    onAddProductClick: () -> Unit = {},
    onManageProductsClick: () -> Unit = {},
    onApproveRequest: (String) -> Unit = {},
    modifier: Modifier = Modifier,
    viewModel: AdminPanelViewModel
) {
    val uiState by viewModel.uiState.collectAsState()
    val windowWidth = with(LocalDensity.current) {
        LocalWindowInfo.current.containerSize.width.toDp()
    }
    LaunchedEffect(windowWidth) {
        viewModel.onWindowWidthChanged(windowWidth)
    }
    // Al regresar del formulario la bandeja debe reflejar la solicitud que acaba de aprobarse.
    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) {
        viewModel.loadRequests()
    }

    AdminPanelViewContent(
        state = uiState,
        onAddProductClick = onAddProductClick,
        onManageProductsClick = onManageProductsClick,
        onApproveRequest = onApproveRequest,
        onRejectRequest = viewModel::onRejectRequest,
        onRetry = viewModel::loadRequests,
        onCelebrationPreviewClick = viewModel::onCelebrationPreviewClick,
        onCelebrationPreviewDismiss = viewModel::onCelebrationPreviewDismiss,
        onHolidayPreviewSelected = viewModel::onHolidayPreviewSelected,
        onBirthdayPreviewChange = viewModel::onBirthdayPreviewChange,
        modifier = modifier
            .fillMaxSize()
            .background(LocalDevicersColors.current.background)
    )
}

/**
 * Ensambla los accesos y la lista de solicitudes pendientes, o la carga y el error cuando corresponde.
 *
 * @param state Estado completo de la bandeja.
 * @param onAddProductClick Acción solicitada al agregar un producto.
 * @param onManageProductsClick Acción solicitada al gestionar el catálogo.
 * @param onApproveRequest Acción solicitada al aprobar una solicitud.
 * @param onRejectRequest Acción solicitada al rechazar una solicitud.
 * @param onRetry Acción solicitada al reintentar una carga fallida.
 * @param onCelebrationPreviewClick Acción solicitada al abrir la vista previa de celebraciones.
 * @param onCelebrationPreviewDismiss Acción solicitada al cerrar la vista previa.
 * @param onHolidayPreviewSelected Acción solicitada al forzar una festividad, o `null` para la fecha real.
 * @param onBirthdayPreviewChange Acción solicitada al activar o desactivar el cumpleaños simulado.
 * @param modifier Modificador aplicado al contenido.
 */
@Composable
fun AdminPanelViewContent(
    state: AdminPanelState,
    onAddProductClick: () -> Unit,
    onManageProductsClick: () -> Unit,
    onApproveRequest: (String) -> Unit,
    onRejectRequest: (String) -> Unit,
    onRetry: () -> Unit,
    modifier: Modifier = Modifier,
    onCelebrationPreviewClick: () -> Unit = {},
    onCelebrationPreviewDismiss: () -> Unit = {},
    onHolidayPreviewSelected: (Holiday?) -> Unit = {},
    onBirthdayPreviewChange: (Boolean) -> Unit = {}
) {
    val colors = LocalDevicersColors.current

    if (state.showCelebrationPreview) {
        CelebrationPreviewDialog(
            holidayPreview = state.holidayPreview,
            birthdayPreviewEnabled = state.birthdayPreviewEnabled,
            onHolidaySelected = onHolidayPreviewSelected,
            onBirthdayPreviewChange = onBirthdayPreviewChange,
            onDismiss = onCelebrationPreviewDismiss
        )
    }

    // Mantiene los mismos márgenes porcentuales que los formularios en ventanas amplias.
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
                AdminPanelActions(
                    onAddProductClick = onAddProductClick,
                    onManageProductsClick = onManageProductsClick
                )
            }
            // Solo llega hasta aquí quien pasó la comprobación de administrador, así que el acceso queda oculto al resto.
            item {
                CelebrationPreviewEntry(
                    holidayPreview = state.holidayPreview,
                    birthdayPreviewEnabled = state.birthdayPreviewEnabled,
                    onClick = onCelebrationPreviewClick
                )
            }
            item {
                Text(
                    text = stringResource(R.string.admin_requests_heading),
                    color = colors.textPrimary,
                    style = MaterialTheme.typography.titleMedium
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
            if (state.requests.isEmpty()) {
                item {
                    Text(
                        text = stringResource(R.string.admin_requests_empty),
                        color = colors.textSecondary,
                        style = MaterialTheme.typography.bodyMedium
                    )
                }
            }
            items(
                state.requests,
                key = { it.id }
            ) { request ->
                AdminRequestCard(
                    request = request,
                    processing = state.processingRequestId == request.id,
                    onApproveClick = { onApproveRequest(request.id) },
                    onRejectClick = { onRejectRequest(request.id) }
                )
            }
            item { Spacer(modifier = Modifier.height(24.dp)) }
        }
    }
}

/** Muestra el panel de administración con una solicitud pendiente de ejemplo. */
@Composable
@Preview(
    showBackground = true,
    heightDp = 900
)
fun AdminPanelViewPreview() {
    DevicersAppTheme {
        DevicersScaffold(topBarStyle = TopBarStyle.AdminPanel) { innerPadding ->
            AdminPanelViewContent(
                state = AdminPanelState(
                    loading = false,
                    requests = listOf(
                        ProductRequestInfo(
                            id = "ejemplo",
                            userId = 1,
                            productName = "WH-1000XM5",
                            imageUrl = null,
                            category = "Audio",
                            brand = "Sony",
                            releaseDate = "12 / 04 / 2026",
                            status = "pending",
                            createdAt = "2026-11-12T10:00:00Z"
                        )
                    )
                ),
                onAddProductClick = {},
                onManageProductsClick = {},
                onApproveRequest = {},
                onRejectRequest = {},
                onRetry = {},
                modifier = Modifier.padding(top = innerPadding.calculateTopPadding())
            )
        }
    }
}
