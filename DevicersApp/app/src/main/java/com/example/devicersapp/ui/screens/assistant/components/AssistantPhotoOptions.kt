package com.example.devicersapp.ui.screens.assistant.components

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.example.devicersapp.R
import com.example.devicersapp.ui.theme.DevicersAppTheme
import com.example.devicersapp.ui.theme.LocalDevicersColors

/**
 * Panel inferior para elegir si la foto se toma con la cámara o se elige de la galería.
 *
 * @param onDismiss Cierra el panel sin elegir.
 * @param onTakePhoto Abre la cámara del sistema.
 * @param onPickFromGallery Abre el selector de fotos del sistema.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AssistantPhotoOptions(
    onDismiss: () -> Unit,
    onTakePhoto: () -> Unit,
    onPickFromGallery: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = LocalDevicersColors.current
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        modifier = modifier,
        containerColor = colors.surface,
        contentColor = colors.textPrimary,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    ) {
        Column(Modifier.fillMaxWidth().padding(bottom = 28.dp)) {
            AssistantPhotoOption(
                iconResId = R.drawable.camera_icon,
                labelResId = R.string.assistant_take_photo,
                onClick = onTakePhoto,
                modifier = Modifier.testTag("assistant_take_photo")
            )
            AssistantPhotoOption(
                iconResId = R.drawable.photo_icon,
                labelResId = R.string.assistant_pick_photo,
                onClick = onPickFromGallery,
                modifier = Modifier.testTag("assistant_pick_photo")
            )
        }
    }
}

/** Vista previa del panel de opciones de foto; se ve completo al ejecutarla en modo interactivo. */
@Composable
@Preview(showBackground = true)
fun AssistantPhotoOptionsPreview() {
    DevicersAppTheme {
        AssistantPhotoOptions(
            onDismiss = {},
            onTakePhoto = {},
            onPickFromGallery = {}
        )
    }
}
