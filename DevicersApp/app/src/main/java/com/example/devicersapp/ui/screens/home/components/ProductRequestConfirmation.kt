package com.example.devicersapp.ui.screens.home.components

import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.window.DialogProperties
import com.example.devicersapp.R
import com.example.devicersapp.ui.theme.DevicersAppTheme
import com.example.devicersapp.ui.theme.LocalDevicersColors

/** Muestra la confirmación del envío hasta que el usuario la cierre. */
@Composable
fun ProductRequestConfirmation(
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = LocalDevicersColors.current
    AlertDialog(
        onDismissRequest = {},
        modifier = modifier,
        properties = DialogProperties(
            dismissOnBackPress = false,
            dismissOnClickOutside = false
        ),
        containerColor = colors.surface,
        title = {
            Text(
                text = stringResource(R.string.product_request_confirmation_title),
                style = MaterialTheme.typography.titleMedium,
                color = colors.textPrimary
            )
        },
        text = {
            Text(
                text = stringResource(R.string.product_request_confirmation_message),
                style = MaterialTheme.typography.bodyMedium,
                color = colors.textSecondary
            )
        },
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text(
                    text = stringResource(R.string.product_request_confirmation_close),
                    color = colors.primaryText
                )
            }
        }
    )
}

/** Muestra la confirmación de la solicitud en la vista previa. */
@Preview(showBackground = true)
@Composable
private fun ProductRequestConfirmationPreview() {
    DevicersAppTheme {
        ProductRequestConfirmation(onDismiss = {})
    }
}
