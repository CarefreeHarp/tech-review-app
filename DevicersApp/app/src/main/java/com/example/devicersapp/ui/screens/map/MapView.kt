package com.example.devicersapp.ui.screens.map

import android.Manifest
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.navigationBarsPadding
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
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import com.example.devicersapp.R
import com.example.devicersapp.ui.screens.map.components.ReviewMap
import com.example.devicersapp.ui.theme.DevicersAppTheme
import com.example.devicersapp.ui.theme.LocalDevicersColors

/**
 * Conecta la pantalla con su ViewModel y con la pregunta de permisos del teléfono.
 * La vista observa el estado para mostrarlo y avisa al ViewModel cuando ocurre una acción.
 *
 * @param viewModel Coordina la carga y las decisiones de ubicación y cámara.
 * @param modifier Ajustes de presentación que recibe la pantalla desde su contenedor.
 */
@Composable
fun MapView(
    viewModel: MapViewModel,
    modifier: Modifier = Modifier
) {
    // Cuando cambia la información del ViewModel, Compose vuelve a mostrar la parte necesaria.
    val state by viewModel.state.collectAsState()
    // Android responde por separado para ubicación precisa y aproximada. Con cualquiera de las
    // dos podemos buscar un punto; la respuesta se envía al ViewModel para decidir qué hacer.
    val launcher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestMultiplePermissions()
    ) { permissions ->
        viewModel.onPermissionResult(
            permissions[Manifest.permission.ACCESS_FINE_LOCATION] == true ||
                permissions[Manifest.permission.ACCESS_COARSE_LOCATION] == true
        )
    }
    // Al abrir la pantalla, preguntamos al ViewModel si hace falta mostrar el permiso. Android
    // puede volver a avisar que la pantalla está visible; el ViewModel evita preguntar otra vez.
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
    // La parte visual recibe el estado completo y avisa al ViewModel si se pulsa «Centrar mapa».
    MapViewContent(
        state = state,
        onCenter = viewModel::centerMap,
        onToggleSatellite = viewModel::toggleSatellite,
        onNorth = viewModel::orientNorth,
        onBearingChanged = viewModel::onBearingChanged,
        modifier = modifier
    )
}

/**
 * Ensambla el mapa, el resultado de la consulta y el botón de encuadre.
 *
 * @param state Datos y destino de cámara que se deben representar.
 * @param onCenter Solicita una nueva posición sin volver a abrir el diálogo de permisos.
 * @param onToggleSatellite Cambia entre el mapa de calles y la vista satelital.
 * @param onNorth Solicita que el mapa vuelva a orientarse hacia el norte.
 * @param onBearingChanged Comunica los giros del mapa para actualizar la brújula.
 * @param modifier Ajustes de tamaño y disposición proporcionados por el contenedor.
 */
@Composable
fun MapViewContent(
    state: MapState,
    onCenter: () -> Unit,
    onToggleSatellite: () -> Unit = {},
    onNorth: () -> Unit = {},
    onBearingChanged: (Float) -> Unit = {},
    modifier: Modifier = Modifier
) {
    // Box permite colocar el mapa al fondo y los mensajes y el botón encima de él.
    Box(modifier = modifier.fillMaxSize().navigationBarsPadding()) {
        ReviewMap(
            state = state,
            onBearingChanged = onBearingChanged,
            modifier = Modifier.fillMaxSize()
        )
        // Estos mensajes describen la consulta de reseñas. El mapa de MapTiler tiene su propia
        // carga: puede aparecer aunque no haya reseñas o la consulta de Firestore haya fallado.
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
        // La brújula gira con el mapa y vuelve a orientar el norte al pulsarla.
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
        // Al pulsar, se pide al ViewModel un nuevo encuadre sin volver a preguntar por permiso.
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

/** Presenta la pantalla del mapa con una carga inicial. */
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
