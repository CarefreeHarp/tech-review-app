package com.example.devicersapp.ui.screens.map

import android.Manifest
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.FilledIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import com.example.devicersapp.R
import com.example.devicersapp.ui.models.MapReview
import com.example.devicersapp.ui.models.ReviewCluster
import com.example.devicersapp.ui.screens.map.components.ReviewMap
import com.example.devicersapp.ui.theme.DevicersAppTheme
import com.example.devicersapp.ui.theme.LocalDevicersColors

/**
 * Conecta la pantalla con su ViewModel y con la solicitud de permisos del teléfono.
 *
 * @param viewModel Coordina la carga, el filtrado temporal y las decisiones de cámara.
 * @param modifier Ajustes de presentación que recibe la pantalla desde su contenedor.
 */
@Composable
fun MapView(
    viewModel: MapViewModel,
    modifier: Modifier = Modifier
) {
    // Observa el estado del ViewModel para recomponer la vista ante cualquier cambio.
    val state by viewModel.state.collectAsState()

    // Permite solicitar permisos de ubicación fina y aproximada en tiempo de ejecución.
    val launcher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestMultiplePermissions()
    ) { permissions ->
        viewModel.onPermissionResult(
            permissions[Manifest.permission.ACCESS_FINE_LOCATION] == true ||
                    permissions[Manifest.permission.ACCESS_COARSE_LOCATION] == true
        )
    }

    // Al abrir la pantalla, verifica si se requiere solicitar permisos de ubicación.
    LifecycleEventEffect(Lifecycle.Event.ON_START) {
        if (viewModel.onMapOpened()) {
            launcher.launch(
                arrayOf(
                    Manifest.permission.ACCESS_FINE_LOCATION,
                    Manifest.permission.ACCESS_COARSE_LOCATION
                )
            )
        }
    }

    // Ensambla el mapa y los controles de interfaz.
    MapViewContent(
        state = state,
        onCenter = viewModel::centerMap,
        onToggleSatellite = viewModel::toggleSatellite,
        onNorth = viewModel::orientNorth,
        onBearingChanged = viewModel::onBearingChanged,
        onClusterClick = viewModel::onClusterClicked,
        onReviewClick = { /* Callback preparado para la navegación al detalle en la tarea #4 */ },
        onZoomChanged = viewModel::onZoomChanged,
        modifier = modifier
    )
}

/**
 * Ensambla el lienzo del mapa, los mensajes de estado y los controles flotantes.
 *
 * @param state Datos actuales y solicitudes de movimiento de la cámara.
 * @param onCenter Solicita volver a centrar el mapa en la ubicación del usuario o Bogotá.
 * @param onToggleSatellite Alterna entre la vista satelital y el estilo de calles.
 * @param onNorth Restablece la orientación del mapa apuntando al norte.
 * @param onBearingChanged Comunica la rotación del mapa para girar el ícono de brújula.
 * @param onClusterClick Solicita abrir o cerrar el despliegue en espiral de un clúster.
 * @param onReviewClick Acción al tocar una reseña individual.
 * @param onZoomChanged Notifica cambios en el nivel de zoom para controlar el mapa de calor.
 * @param modifier Modificador de diseño del contenedor.
 */
@Composable
fun MapViewContent(
    state: MapState,
    onCenter: () -> Unit,
    onToggleSatellite: () -> Unit = {},
    onNorth: () -> Unit = {},
    onBearingChanged: (Float) -> Unit = {},
    onClusterClick: (ReviewCluster) -> Unit = {},
    onReviewClick: (MapReview) -> Unit = {},
    onZoomChanged: (Double) -> Unit = {},
    modifier: Modifier = Modifier
) {
    Box(modifier = modifier.fillMaxSize().navigationBarsPadding()) {
        ReviewMap(
            state = state,
            onBearingChanged = onBearingChanged,
            onClusterClick = onClusterClick,
            onReviewClick = onReviewClick,
            onZoomChanged = onZoomChanged,
            modifier = Modifier.fillMaxSize()
        )

        // Muestra avisos sobre el estado de la consulta inicial de reseñas.
        if (state.loading || state.error || state.reviews.isEmpty()) {
            Column(
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .background(LocalDevicersColors.current.surface)
                    .padding(8.dp)
            ) {
                when {
                    state.loading -> Text(stringResource(R.string.map_loading))
                    state.error -> Text(stringResource(R.string.map_load_error))
                    state.reviews.isEmpty() -> Text(stringResource(R.string.map_empty))
                }
            }
        }

        // Aviso cuando el usuario deniega el permiso de ubicación.
        if (state.permissionDenied) {
            Text(
                text = stringResource(R.string.map_location_permission_denied),
                color = LocalDevicersColors.current.textPrimary,
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .padding(top = 56.dp)
                    .background(LocalDevicersColors.current.surface)
                    .padding(8.dp)
            )
        }

        // Botón flotante para restablecer la orientación al norte.
        FilledIconButton(
            onClick = onNorth,
            modifier = Modifier
                .align(Alignment.TopEnd)
                .padding(16.dp)
                .size(48.dp),
            colors = IconButtonDefaults.filledIconButtonColors(
                containerColor = LocalDevicersColors.current.primary,
                contentColor = LocalDevicersColors.current.textOnPrimary
            )
        ) {
            Icon(
                painter = painterResource(R.drawable.north_icon),
                contentDescription = stringResource(R.string.map_compass),
                modifier = Modifier
                    .size(24.dp)
                    .graphicsLayer { rotationZ = -state.bearing }
            )
        }

        // Botón flotante para alternar entre vista satelital y mapa base.
        FilledIconButton(
            onClick = onToggleSatellite,
            modifier = Modifier
                .align(Alignment.BottomStart)
                .padding(16.dp)
                .size(64.dp),
            colors = IconButtonDefaults.filledIconButtonColors(
                containerColor = LocalDevicersColors.current.primary,
                contentColor = LocalDevicersColors.current.textOnPrimary
            )
        ) {
            Icon(
                painter = painterResource(R.drawable.layers_icon),
                contentDescription = stringResource(
                    if (state.satellite) R.string.map_style_streets else R.string.map_style_satellite
                ),
                modifier = Modifier.size(30.dp)
            )
        }

        // Botón flotante para reencuadrar la vista en la posición actual.
        FilledIconButton(
            onClick = onCenter,
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(16.dp)
                .size(64.dp),
            colors = IconButtonDefaults.filledIconButtonColors(
                containerColor = LocalDevicersColors.current.primary,
                contentColor = LocalDevicersColors.current.textOnPrimary
            )
        ) {
            Icon(
                painter = painterResource(R.drawable.centermap_icon),
                contentDescription = stringResource(R.string.map_center),
                modifier = Modifier.size(30.dp)
            )
        }
    }
}

/** Previsualización de la pantalla del mapa en estado de reposo. */
@Preview(showBackground = true)
@Composable
fun MapViewPreview() {
    DevicersAppTheme {
        MapViewContent(
            state = MapState(),
            onCenter = {}
        )
    }
}