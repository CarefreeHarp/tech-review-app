package com.example.devicersapp.ui.screens.chats.components

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.example.devicersapp.R
import com.example.devicersapp.ui.models.UserNoteInfo
import com.example.devicersapp.ui.theme.DevicersAppTheme
import com.example.devicersapp.ui.theme.LocalDevicersColors

/**
 * Diálogo para escribir, cambiar o borrar la nota propia.
 *
 * @param draft Texto que se está escribiendo.
 * @param hasNote Indica si ya hay una nota publicada, para ofrecer borrarla.
 * @param saving Bloquea los botones mientras se guarda.
 * @param errorResId Aviso si no se pudo guardar.
 * @param onDraftChange Actualiza el texto.
 * @param onPublish Publica la nota.
 * @param onDelete Borra la nota publicada.
 * @param onDismiss Cierra el diálogo sin guardar.
 */
@Composable
fun NoteEditorDialog(
    draft: String,
    hasNote: Boolean,
    saving: Boolean,
    errorResId: Int?,
    onDraftChange: (String) -> Unit,
    onPublish: () -> Unit,
    onDelete: () -> Unit,
    onDismiss: () -> Unit
) {
    val colors = LocalDevicersColors.current
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = colors.surface,
        title = {
            Text(stringResource(R.string.note_editor_title), color = colors.textPrimary)
        },
        text = {
            Column {
                OutlinedTextField(
                    value = draft,
                    onValueChange = onDraftChange,
                    enabled = !saving,
                    placeholder = { Text(stringResource(R.string.note_editor_hint)) },
                    supportingText = {
                        Text(
                            stringResource(
                                R.string.note_editor_counter,
                                draft.length,
                                UserNoteInfo.MAX_LENGTH
                            )
                        )
                    },
                    maxLines = 3,
                    modifier = Modifier.testTag("note_editor_field"),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedTextColor = colors.textPrimary,
                        unfocusedTextColor = colors.textPrimary,
                        focusedBorderColor = colors.primaryText,
                        unfocusedBorderColor = colors.border,
                        cursorColor = colors.primaryText,
                        focusedPlaceholderColor = colors.textSecondary,
                        unfocusedPlaceholderColor = colors.textSecondary,
                        focusedSupportingTextColor = colors.textSecondary,
                        unfocusedSupportingTextColor = colors.textSecondary
                    )
                )
                Text(
                    stringResource(R.string.note_editor_visibility),
                    color = colors.textSecondary,
                    style = MaterialTheme.typography.bodySmall
                )
                errorResId?.let {
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(stringResource(it), color = colors.error, style = MaterialTheme.typography.bodySmall)
                }
            }
        },
        confirmButton = {
            TextButton(
                onClick = onPublish,
                enabled = !saving && draft.isNotBlank(),
                modifier = Modifier.testTag("note_publish")
            ) {
                Text(stringResource(R.string.note_publish), color = colors.primaryText)
            }
        },
        dismissButton = {
            if (hasNote) {
                TextButton(onClick = onDelete, enabled = !saving, modifier = Modifier.testTag("note_delete")) {
                    Text(stringResource(R.string.note_delete), color = colors.error)
                }
            }
            TextButton(onClick = onDismiss, enabled = !saving) {
                Text(stringResource(R.string.note_cancel), color = colors.textSecondary)
            }
        }
    )
}

/** Vista previa del diálogo con una nota escrita. */
@Preview
@Composable
fun NoteEditorDialogPreview() {
    DevicersAppTheme {
        NoteEditorDialog(
            draft = "Probando los audífonos nuevos",
            hasNote = true,
            saving = false,
            errorResId = null,
            onDraftChange = {},
            onPublish = {},
            onDelete = {},
            onDismiss = {}
        )
    }
}
