package com.example.devicersapp.ui.screens.rate_product.components

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import com.example.devicersapp.R
import com.example.devicersapp.ui.theme.DevicersAppTheme
import com.example.devicersapp.ui.theme.LocalDevicersColors

/**
 * Presenta la elección de compartir ubicación y avisa que el punto puede ser aproximado.
 * La pantalla controla el permiso y el estado; este componente solo muestra y comunica la elección.
 *
 * @param checked Indica si se desea adjuntar la ubicación a esta reseña.
 * @param enabled Permite desactivar la interacción mientras se publica.
 * @param onCheckedChange Comunica al contenedor la nueva elección del usuario.
 * @param modifier Ajustes de presentación proporcionados por el contenedor.
 */
@Composable
fun ShareReviewLocation(
    checked: Boolean,
    enabled: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = stringResource(R.string.review_share_location),
                color = LocalDevicersColors.current.textPrimary,
                style = MaterialTheme.typography.bodyLarge
            )
            Text(
                text = stringResource(R.string.review_location_approximate),
                color = LocalDevicersColors.current.textSecondary,
                style = MaterialTheme.typography.bodySmall
            )
        }
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            enabled = enabled,
            colors = SwitchDefaults.colors(
                checkedThumbColor = LocalDevicersColors.current.textOnPrimary,
                checkedTrackColor = LocalDevicersColors.current.primary,
                uncheckedThumbColor = LocalDevicersColors.current.textSecondary,
                uncheckedTrackColor = LocalDevicersColors.current.surfaceSecondary,
                uncheckedBorderColor = LocalDevicersColors.current.border
            )
        )
    }
}

/** Presenta la opción de ubicación antes de compartirla. */
@Preview(showBackground = true)
@Composable
fun ShareReviewLocationPreview() {
    DevicersAppTheme {
        ShareReviewLocation(
            checked = false,
            enabled = true,
            onCheckedChange = {}
        )
    }
}
