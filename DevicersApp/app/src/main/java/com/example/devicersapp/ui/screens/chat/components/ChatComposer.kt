package com.example.devicersapp.ui.screens.chat.components

import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import coil3.compose.AsyncImage
import com.example.devicersapp.R
import com.example.devicersapp.ui.theme.DevicersAppTheme
import com.example.devicersapp.ui.theme.LocalDevicersColors

/** Editor controlado: no guarda texto, selección de imagen ni estado de envío dentro del componente. */
@Composable
fun ChatComposer(
    text: String,
    photoUri: String?,
    isSending: Boolean,
    onTextChange: (String) -> Unit,
    onSelectPhoto: () -> Unit,
    onRemovePhoto: () -> Unit,
    onSend: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = LocalDevicersColors.current
    val removePhotoDescription = stringResource(R.string.chat_remove_photo)
    Surface(
        modifier = modifier.fillMaxWidth(),
        color = colors.surface
    ) {
        Column(Modifier.padding(12.dp)) {
            if (photoUri != null) Row(verticalAlignment = Alignment.CenterVertically) {
                AsyncImage(
                    model = photoUri,
                    contentDescription = stringResource(R.string.chat_photo),
                    modifier = Modifier.size(72.dp)
                )
                IconButton(
                    onClick = onRemovePhoto,
                    enabled = !isSending,
                    modifier = Modifier.semantics { contentDescription = removePhotoDescription })
                {
                    Text(
                        stringResource(R.string.chat_remove_photo_symbol),
                        color = colors.primaryText,
                        style = MaterialTheme.typography.titleLarge
                    )
                }
            }
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                IconButton(
                    onClick = onSelectPhoto,
                    enabled = !isSending,
                    modifier = Modifier.testTag("chat_attach_photo")
                ) {
                    Icon(
                        painterResource(R.drawable.photo_icon),
                        stringResource(R.string.chat_select_photo),
                        tint = colors.primaryText,
                        modifier = Modifier.size(24.dp)
                    )
                }
                OutlinedTextField(
                    value = text,
                    onValueChange = onTextChange,
                    enabled = !isSending,
                    placeholder = { Text(stringResource(R.string.chat_input_hint)) },
                    maxLines = 4,
                    modifier = Modifier.weight(1f).testTag("chat_input"),
                    textStyle = MaterialTheme.typography.bodyMedium,
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedTextColor = colors.textPrimary,
                        unfocusedTextColor = colors.textPrimary,
                        focusedBorderColor = colors.primaryText,
                        unfocusedBorderColor = colors.border,
                        cursorColor = colors.primaryText,
                        focusedPlaceholderColor = colors.textSecondary,
                        unfocusedPlaceholderColor = colors.textSecondary
                    )
                )
                IconButton(
                    onClick = onSend,
                    enabled = !isSending && (text.isNotBlank() || photoUri != null),
                    modifier = Modifier.testTag("chat_send")
                ) {
                    if (isSending) CircularProgressIndicator(
                        Modifier.size(22.dp),
                        color = colors.primaryText
                    )
                    else Icon(
                        painterResource(R.drawable.send_icon),
                        stringResource(R.string.chat_send),
                        tint = colors.primaryText,
                        modifier = Modifier.size(24.dp)
                    )
                }
            }
        }
    }
}

/** Previsualiza el editor vacío como componente controlado. */
@Preview(showBackground = true)
@Composable
private fun ChatComposerPreview() {
    DevicersAppTheme {
        ChatComposer(
            "",
            null,
            false,
            {},
            {},
            {},
            {})
    }
}
