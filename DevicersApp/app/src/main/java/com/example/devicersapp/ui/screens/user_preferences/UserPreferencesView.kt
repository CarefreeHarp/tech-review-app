package com.example.devicersapp.ui.screens.user_preferences

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalWindowInfo
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.example.devicersapp.ui.screens.user_preferences.components.UserPreferencesHeader
import com.example.devicersapp.ui.utils.adaptive.AppWindowSize
import com.example.devicersapp.ui.theme.DevicersAppTheme
import com.example.devicersapp.ui.theme.LocalDevicersColors
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Switch
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.TextButton
import androidx.compose.material3.SwitchDefaults
import com.example.devicersapp.ui.models.UserPreferences
import com.example.devicersapp.R


/** Observa la presentación independiente de preferencias dentro del contenedor estándar. */
@Composable
fun UserPreferencesView(
    viewModel: UserPreferencesViewModel,
    modifier: Modifier = Modifier,
    onBackClick: () -> Unit = {}
) {
    val state by viewModel.uiState.collectAsState()
    val windowWidth = with(LocalDensity.current) {
        LocalWindowInfo.current.containerSize.width.toDp()
    }
    LaunchedEffect(windowWidth) {
        viewModel.onWindowWidthChanged(windowWidth)
    }
    Scaffold(
        modifier = modifier.fillMaxSize(),
        containerColor = LocalDevicersColors.current.background,
        topBar = {
            UserPreferencesHeader(
                state.titleResId,
                onBackClick
            )
        }) { padding ->
        UserPreferencesViewContent(
            state = state,
            onPrivateAccountChanged = viewModel::onPrivateAccountChanged,
            onHideLikeCountsChanged = viewModel::onHideLikeCountsChanged,
            onRetry = viewModel::loadPreferences,
            modifier = Modifier
                .padding(padding)
                .fillMaxSize()
        )
    }
}

/** Muestra el mensaje provisional del contenido, sin preferencias o datos de usuario. */

@Composable
fun UserPreferencesViewContent(
    state: UserPreferencesState,
    onPrivateAccountChanged: (Boolean) -> Unit,
    onHideLikeCountsChanged: (Boolean) -> Unit,
    onRetry: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = LocalDevicersColors.current

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(colors.background),
        contentAlignment = Alignment.TopCenter
    ) {
        Column(
            modifier = Modifier
                .fillMaxHeight()
                .fillMaxWidth(state.contentWidthFraction)
                .verticalScroll(rememberScrollState())
                .padding(
                    horizontal =
                        if (state.windowSize == AppWindowSize.Compact)
                            20.dp
                        else 0.dp,
                    vertical = 20.dp
                ),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Text(
                text = "Privacidad",
                style = MaterialTheme.typography.titleMedium,
                color = colors.textPrimary
            )

            if (state.isLoading) {
                CircularProgressIndicator()
            } else {

                PreferenceSwitch(
                    title = "Cuenta privada",
                    description =
                        "Las personas deberán enviarte una " +
                                "solicitud para seguirte.",
                    checked = state.preferences.isPrivateAccount,
                    enabled = !state.isSaving &&
                            state.errorMessage == null,
                    onCheckedChange = onPrivateAccountChanged
                )

                PreferenceSwitch(
                    title = "Ocultar cantidad de likes",
                    description =
                        "Otras personas podrán dar like a tus " +
                                "reseñas, pero no verán el contador.",
                    checked = state.preferences.hideLikeCounts,
                    enabled = !state.isSaving &&
                            state.errorMessage == null,
                    onCheckedChange = onHideLikeCountsChanged
                )

                if (state.isSaving) {
                    LinearProgressIndicator(
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }

            state.errorMessage?.let { error ->
                Text(
                    text = error,
                    color = MaterialTheme.colorScheme.error
                )

                TextButton(onClick = onRetry) {
                    Text("Reintentar")
                }
            }


            Text(
                text = "Funcionalidad en desarrollo: las cuentas privadas " +
                        "requieren aprobación para nuevos seguidores. " +
                        "Las restricciones de acceso todavía no están " +
                        "completamente implementadas.",
                style = MaterialTheme.typography.bodySmall,
                color = colors.textSecondary
            )
        }
    }
}


@Composable
private fun PreferenceSwitch(
    title: String,
    description: String,
    checked: Boolean,
    enabled: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    val colors = LocalDevicersColors.current

    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        Column(
            modifier = Modifier.weight(1f)
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.bodyLarge,
                color = colors.textPrimary
            )

            Text(
                text = description,
                style = MaterialTheme.typography.bodySmall,
                color = colors.textSecondary
            )
        }

        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            enabled = enabled,
            colors = SwitchDefaults.colors(
                // Switch activado
                checkedTrackColor = colors.primary,
                checkedThumbColor = colors.textOnPrimary,
                checkedBorderColor = colors.primary,

                // Switch desactivado
                uncheckedTrackColor = colors.surfaceSecondary,
                uncheckedThumbColor = colors.textSecondary,
                uncheckedBorderColor = colors.border,

                // Switch activado, pero deshabilitado
                disabledCheckedTrackColor = colors.primary.copy(
                    alpha = 0.38f
                ),
                disabledCheckedThumbColor = colors.textOnPrimary,

                // Switch desactivado y deshabilitado
                disabledUncheckedTrackColor = colors.surfaceSecondary,
                disabledUncheckedThumbColor = colors.textSecondary.copy(
                    alpha = 0.38f
                ),
                disabledUncheckedBorderColor = colors.border
            )
        )
    }
}


/**
 * Previsualiza la pantalla completa de preferencias,
 * incluyendo el encabezado, sin utilizar ViewModel
 * ni realizar consultas a Firestore.
 */
@Composable
private fun UserPreferencesScreenPreviewContent() {
    val colors = LocalDevicersColors.current

    Scaffold(
        modifier = Modifier.fillMaxSize(),
        containerColor = colors.background,
        topBar = {
            UserPreferencesHeader(
                titleResId = R.string.user_preferences_title,
                onBackClick = {}
            )
        }
    ) { padding ->

        UserPreferencesViewContent(
            state = UserPreferencesState(
                isLoading = false,
                preferences = UserPreferences(
                    isPrivateAccount = false,
                    hideLikeCounts = true
                )
            ),
            onPrivateAccountChanged = {},
            onHideLikeCountsChanged = {},
            onRetry = {},
            modifier = Modifier
                .padding(padding)
                .fillMaxSize()
        )
    }
}

/**
 * Preview de preferencias en modo claro.
 */
@Preview(
    name = "Privacidad - Modo claro",
    showBackground = true,
    heightDp = 900
)
@Composable
fun UserPreferencesViewPreview() {
    DevicersAppTheme(darkTheme = false) {
        UserPreferencesScreenPreviewContent()
    }
}

/**
 * Preview de preferencias en modo oscuro.
 */
@Preview(
    name = "Privacidad - Modo oscuro",
    showBackground = true,
    heightDp = 900
)
@Composable
fun UserPreferencesViewDarkPreview() {
    DevicersAppTheme(darkTheme = true) {
        UserPreferencesScreenPreviewContent()
    }
}
