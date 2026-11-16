package com.example.devicersapp.ui.screens.assistant.components

import androidx.annotation.DrawableRes
import androidx.annotation.StringRes
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.example.devicersapp.R
import com.example.devicersapp.ui.theme.DevicersAppTheme
import com.example.devicersapp.ui.theme.LocalDevicersColors

/**
 * Fila tocable del panel de fotos con un icono y su texto, como «Tomar foto».
 *
 * @param iconResId Icono que acompaña la opción.
 * @param labelResId Texto de la opción.
 * @param onClick Acción al tocar la fila completa.
 */
@Composable
fun AssistantPhotoOption(
    @DrawableRes iconResId: Int,
    @StringRes labelResId: Int,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = LocalDevicersColors.current
    Row(
        modifier = modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(horizontal = 24.dp, vertical = 16.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        Icon(
            painter = painterResource(iconResId),
            contentDescription = null,
            tint = colors.primaryText,
            modifier = Modifier.size(24.dp)
        )
        Text(
            text = stringResource(labelResId),
            style = MaterialTheme.typography.bodyLarge
        )
    }
}

/** Vista previa de la opción para tomar una foto con la cámara. */
@Composable
@Preview(showBackground = true)
fun AssistantPhotoOptionPreview() {
    DevicersAppTheme {
        AssistantPhotoOption(
            iconResId = R.drawable.camera_icon,
            labelResId = R.string.assistant_take_photo,
            onClick = {}
        )
    }
}
