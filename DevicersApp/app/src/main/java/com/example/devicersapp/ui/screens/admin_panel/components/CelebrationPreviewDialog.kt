package com.example.devicersapp.ui.screens.admin_panel.components

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.RadioButton
import androidx.compose.material3.RadioButtonDefaults
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.example.devicersapp.R
import com.example.devicersapp.ui.models.Holiday
import com.example.devicersapp.ui.theme.DevicersAppTheme
import com.example.devicersapp.ui.theme.LocalDevicersColors

/**
 * Diálogo de la vista previa de celebraciones: fuerza una festividad o simula el cumpleaños del administrador.
 * Cada elección se comunica al tocarla, así que el botón final solo cierra el diálogo.
 *
 * @param holidayPreview Festividad forzada, o `null` si se sigue la fecha real.
 * @param birthdayPreviewEnabled Indica si se simula el cumpleaños del administrador.
 * @param onHolidaySelected Acción solicitada al elegir una festividad, o `null` para la fecha real.
 * @param onBirthdayPreviewChange Acción solicitada al activar o desactivar la simulación del cumpleaños.
 * @param onDismiss Acción solicitada al cerrar el diálogo.
 * @param modifier Modificador aplicado al diálogo.
 */
@Composable
fun CelebrationPreviewDialog(
    holidayPreview: Holiday?,
    birthdayPreviewEnabled: Boolean,
    onHolidaySelected: (Holiday?) -> Unit,
    onBirthdayPreviewChange: (Boolean) -> Unit,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = LocalDevicersColors.current
    AlertDialog(
        onDismissRequest = onDismiss,
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text(
                    text = stringResource(R.string.admin_celebration_preview_done),
                    color = colors.primaryText,
                    style = MaterialTheme.typography.labelLarge
                )
            }
        },
        modifier = modifier.testTag("admin_celebration_preview_dialog"),
        title = {
            Text(
                text = stringResource(R.string.admin_celebration_preview),
                style = MaterialTheme.typography.titleLarge
            )
        },
        text = {
            // El desplazamiento evita cortar las opciones en pantallas bajas o con fuente grande.
            Column(modifier = Modifier.verticalScroll(rememberScrollState())) {
                // selectableGroup agrupa las opciones para que los lectores de pantalla las anuncien como una lista.
                Column(modifier = Modifier.selectableGroup()) {
                    (listOf<Holiday?>(null) + Holiday.entries).forEach { option ->
                        val selected = option == holidayPreview
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 48.dp)
                                .selectable(
                                    selected = selected,
                                    role = Role.RadioButton,
                                    onClick = { onHolidaySelected(option) }
                                ),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            // La fila entera recibe el toque; el botón solo indica la selección.
                            RadioButton(
                                selected = selected,
                                onClick = null,
                                colors = RadioButtonDefaults.colors(
                                    selectedColor = colors.primary,
                                    unselectedColor = colors.textSecondary
                                )
                            )
                            Spacer(modifier = Modifier.width(12.dp))
                            Text(
                                text = stringResource(option?.nameResId ?: R.string.admin_celebration_preview_automatic),
                                color = colors.textPrimary,
                                style = MaterialTheme.typography.bodyLarge
                            )
                        }
                    }
                }
                HorizontalDivider(
                    modifier = Modifier.padding(vertical = 8.dp),
                    color = colors.border
                )
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 48.dp)
                        .toggleable(
                            value = birthdayPreviewEnabled,
                            role = Role.Switch,
                            onValueChange = onBirthdayPreviewChange
                        ),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = stringResource(R.string.admin_celebration_preview_birthday),
                            color = colors.textPrimary,
                            style = MaterialTheme.typography.bodyLarge
                        )
                        Text(
                            text = stringResource(R.string.admin_celebration_preview_birthday_support),
                            color = colors.textSecondary,
                            style = MaterialTheme.typography.bodySmall
                        )
                    }
                    Switch(
                        checked = birthdayPreviewEnabled,
                        onCheckedChange = null,
                        colors = SwitchDefaults.colors(
                            checkedThumbColor = colors.textOnPrimary,
                            checkedTrackColor = colors.primary,
                            uncheckedThumbColor = colors.textSecondary,
                            uncheckedTrackColor = colors.surfaceSecondary,
                            uncheckedBorderColor = colors.border
                        )
                    )
                }
                Spacer(modifier = Modifier.height(12.dp))
                Text(
                    text = stringResource(R.string.admin_celebration_preview_note),
                    color = colors.textSecondary,
                    style = MaterialTheme.typography.bodySmall
                )
            }
        },
        containerColor = colors.surface,
        titleContentColor = colors.textPrimary,
        textContentColor = colors.textPrimary
    )
}

/** Muestra el diálogo con Halloween forzado. */
@Composable
@Preview(showBackground = true)
fun CelebrationPreviewDialogPreview() {
    DevicersAppTheme {
        CelebrationPreviewDialog(
            holidayPreview = Holiday.HALLOWEEN,
            birthdayPreviewEnabled = false,
            onHolidaySelected = {},
            onBirthdayPreviewChange = {},
            onDismiss = {}
        )
    }
}
