package com.example.devicersapp.ui.screens.edit_profile.components

import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import com.example.devicersapp.R
import com.example.devicersapp.ui.theme.DevicersAppTheme
import com.example.devicersapp.ui.theme.LocalDevicersColors

/** Pide confirmar la eliminación de la cuenta y bloquea acciones mientras se procesa. */
@Composable
fun DeleteAccountDialog(
    onConfirm: () -> Unit,
    onDismiss: () -> Unit,
    inProgress: Boolean = false,
    modifier: Modifier = Modifier
) {
    val colors = LocalDevicersColors.current
    AlertDialog(
        onDismissRequest = { if (!inProgress) onDismiss() },
        modifier = modifier,
        containerColor = colors.surface,
        title = {
            Text(
                text = stringResource(R.string.delete_account_title),
                style = MaterialTheme.typography.titleMedium,
                color = colors.textPrimary
            )
        },
        text = {
            Text(
                text = stringResource(R.string.delete_account_confirmation),
                style = MaterialTheme.typography.bodyMedium,
                color = colors.textSecondary
            )
        },
        confirmButton = {
            TextButton(
                onClick = onConfirm,
                enabled = !inProgress
            ) {
                Text(
                    text = stringResource(R.string.delete_account_confirm),
                    color = colors.error
                )
            }
        },
        dismissButton = {
            TextButton(
                onClick = onDismiss,
                enabled = !inProgress
            ) {
                Text(
                    text = stringResource(R.string.edit_profile_cancel),
                    color = colors.primaryText
                )
            }
        }
    )
}

/** Previsualiza la confirmación sin iniciar la eliminación. */
@Preview(showBackground = true)
@Composable
private fun DeleteAccountDialogPreview() {
    DevicersAppTheme {
        DeleteAccountDialog(
            onConfirm = {},
            onDismiss = {}
        )
    }
}
