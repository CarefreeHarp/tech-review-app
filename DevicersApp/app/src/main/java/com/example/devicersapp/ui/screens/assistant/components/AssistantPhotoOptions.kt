package com.example.devicersapp.ui.screens.assistant.components

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.example.devicersapp.R
import com.example.devicersapp.ui.theme.LocalDevicersColors

/** Panel inferior para elegir si la foto se toma con la cámara o se elige de la galería. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AssistantPhotoOptions(
    onDismiss: () -> Unit,
    onTakePhoto: () -> Unit,
    onPickFromGallery: () -> Unit
) {
    val colors = LocalDevicersColors.current
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        containerColor = colors.surface,
        contentColor = colors.textPrimary,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    ) {
        Column(Modifier.fillMaxWidth().padding(bottom = 28.dp)) {
            PhotoOption(
                iconResId = R.drawable.camera_icon,
                labelResId = R.string.assistant_take_photo,
                onClick = onTakePhoto,
                modifier = Modifier.testTag("assistant_take_photo")
            )
            PhotoOption(
                iconResId = R.drawable.photo_icon,
                labelResId = R.string.assistant_pick_photo,
                onClick = onPickFromGallery,
                modifier = Modifier.testTag("assistant_pick_photo")
            )
        }
    }
}

@Composable
private fun PhotoOption(
    iconResId: Int,
    labelResId: Int,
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
