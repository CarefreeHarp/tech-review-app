package com.example.devicersapp.ui.screens.review.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.example.devicersapp.R
import com.example.devicersapp.ui.theme.CardMetadataText
import com.example.devicersapp.ui.theme.DevicersAppTheme
import com.example.devicersapp.ui.theme.LocalDevicersColors
import com.example.devicersapp.ui.utils.profile.asUserHandle

/**
 * Indica sobre el compositor a qué comentario se está respondiendo y permite cancelar esa respuesta.
 *
 * @param authorName Nombre de usuario del autor del comentario, sin el prefijo `@`.
 * @param onCancel Acción solicitada para dejar de responder al comentario.
 * @param modifier Modificador aplicado al aviso.
 * @param enabled Permite cancelar; se desactiva mientras se publica la respuesta.
 */
@Composable
fun ReplyTargetBanner(
    authorName: String,
    onCancel: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true
) {
    val colors = LocalDevicersColors.current

    Row(
        modifier = modifier
            .fillMaxWidth()
            // El fondo opaco evita que el hilo que se desplaza por detrás se mezcle con el aviso.
            .background(colors.background)
            .padding(start = 20.dp, end = 8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = stringResource(R.string.review_replying_to, authorName.asUserHandle()),
            style = CardMetadataText,
            color = colors.textSecondary,
            modifier = Modifier.weight(1f)
        )
        TextButton(onClick = onCancel, enabled = enabled) {
            // Usa el mismo estilo que la acción "Responder" de cada comentario.
            Text(
                text = stringResource(R.string.review_reply_cancel),
                style = CardMetadataText,
                color = colors.primaryText
            )
        }
    }
}

/** Muestra una vista previa del aviso de respuesta a un comentario. */
@Composable
@Preview(showBackground = true)
fun ReplyTargetBannerPreview() {
    DevicersAppTheme {
        ReplyTargetBanner(authorName = "prueba2", onCancel = {})
    }
}
