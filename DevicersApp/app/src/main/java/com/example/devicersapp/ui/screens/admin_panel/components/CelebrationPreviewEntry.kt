package com.example.devicersapp.ui.screens.admin_panel.components

import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.example.devicersapp.R
import com.example.devicersapp.ui.models.Holiday
import com.example.devicersapp.ui.theme.DevicersAppTheme
import com.example.devicersapp.ui.theme.LocalDevicersColors

/**
 * Acceso a la vista previa de celebraciones; muestra qué está activo en este teléfono.
 *
 * @param holidayPreview Festividad forzada, o `null` si se sigue la fecha real.
 * @param birthdayPreviewEnabled Indica si se simula el cumpleaños del administrador.
 * @param onClick Acción solicitada al abrir el diálogo de la vista previa.
 * @param modifier Modificador aplicado a la tarjeta.
 */
@Composable
fun CelebrationPreviewEntry(
    holidayPreview: Holiday?,
    birthdayPreviewEnabled: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = LocalDevicersColors.current
    val selection = stringResource(holidayPreview?.nameResId ?: R.string.admin_celebration_preview_automatic)
    // El estado visible evita que alguien olvide una vista previa activa al terminar una demostración.
    val status = if (birthdayPreviewEnabled) {
        stringResource(R.string.admin_celebration_preview_status_birthday, selection)
    } else {
        stringResource(R.string.admin_celebration_preview_status, selection)
    }

    Surface(
        onClick = onClick,
        modifier = modifier
            .fillMaxWidth()
            .testTag("admin_celebration_preview"),
        shape = RoundedCornerShape(12.dp),
        color = colors.surface
    ) {
        Row(
            modifier = Modifier.padding(16.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Decorativo: el título ya describe la acción para los lectores de pantalla.
            Image(
                painter = painterResource(R.drawable.holiday_party_hat),
                contentDescription = null,
                modifier = Modifier.size(32.dp)
            )
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = stringResource(R.string.admin_celebration_preview),
                    color = colors.textPrimary,
                    style = MaterialTheme.typography.titleSmall
                )
                Text(
                    text = status,
                    color = colors.textSecondary,
                    style = MaterialTheme.typography.bodySmall
                )
            }
        }
    }
}

/** Muestra el acceso con Navidad forzada y el cumpleaños simulado. */
@Composable
@Preview(showBackground = true)
fun CelebrationPreviewEntryPreview() {
    DevicersAppTheme {
        CelebrationPreviewEntry(
            holidayPreview = Holiday.CHRISTMAS,
            birthdayPreviewEnabled = true,
            onClick = {},
            modifier = Modifier.padding(16.dp)
        )
    }
}
