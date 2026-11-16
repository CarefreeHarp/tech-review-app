package com.example.devicersapp.ui.screens.review.components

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

/**
 * Pide confirmación antes de eliminar un comentario propio, porque la acción no se puede deshacer.
 *
 * @param onConfirm Acción solicitada al confirmar la eliminación.
 * @param onDismiss Acción solicitada al cancelar o cerrar el diálogo.
 * @param inProgress Bloquea ambos botones mientras la eliminación se está guardando.
 * @param modifier Modificador aplicado al diálogo.
 */
@Composable
fun DeleteCommentDialog(
    onConfirm: () -> Unit,
    onDismiss: () -> Unit,
    inProgress: Boolean = false,
    modifier: Modifier = Modifier
) {
    val colors = LocalDevicersColors.current
    AlertDialog(
        onDismissRequest = onDismiss,
        modifier = modifier,
        containerColor = colors.surface,
        title = {
            Text(
                text = stringResource(R.string.review_comment_delete_title),
                style = MaterialTheme.typography.titleMedium,
                color = colors.textPrimary
            )
        },
        text = {
            Text(
                text = stringResource(R.string.review_comment_delete_message),
                style = MaterialTheme.typography.bodyMedium,
                color = colors.textSecondary
            )
        },
        confirmButton = {
            TextButton(onClick = onConfirm, enabled = !inProgress) {
                // El color de error distingue la acción destructiva de la cancelación.
                Text(
                    text = stringResource(R.string.review_comment_delete_confirm),
                    color = colors.error
                )
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss, enabled = !inProgress) {
                Text(
                    text = stringResource(R.string.review_comment_delete_cancel),
                    color = colors.primaryText
                )
            }
        }
    )
}

/** Muestra el diálogo de confirmación para eliminar un comentario. */
@Preview(showBackground = true)
@Composable
private fun DeleteCommentDialogPreview() {
    DevicersAppTheme {
        DeleteCommentDialog(
            onConfirm = {},
            onDismiss = {}
        )
    }
}
