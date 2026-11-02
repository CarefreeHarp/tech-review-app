package com.example.devicersapp.ui.screens.profile.components

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.example.devicersapp.R
import com.example.devicersapp.ui.theme.DevicersAppTheme
import com.example.devicersapp.ui.theme.LocalDevicersColors

/** Acción de conversación exclusiva del perfil ajeno, con el mismo ancho y alto que Seguir. */
@Composable
fun ProfileMessageButton(
    enabled: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = LocalDevicersColors.current
    Button(
        onClick = onClick,
        enabled = enabled,
        modifier = modifier.padding(top = 10.dp).fillMaxWidth().height(48.dp).testTag("profile_message"),
        shape = RoundedCornerShape(12.dp),
        colors = ButtonDefaults.buttonColors(
            containerColor = colors.primary,
            contentColor = colors.textOnPrimary
        )
    ) {
        Text(
            stringResource(R.string.chat_start_message),
            style = MaterialTheme.typography.labelLarge
        )
    }
}

/** Previsualiza la acción con las dimensiones compartidas del perfil. */
@Preview(showBackground = true)
@Composable
private fun ProfileMessageButtonPreview() {
    DevicersAppTheme {
        ProfileMessageButton(
            true,
            {})
    }
}
