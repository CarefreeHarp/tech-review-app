package com.example.devicersapp.ui.screens.search_product.components

import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.example.devicersapp.R
import com.example.devicersapp.ui.theme.DevicersAppTheme
import com.example.devicersapp.ui.theme.LocalDevicersColors

/**
 * Botón flotante redondo de la búsqueda que abre el asistente de productos con IA.
 *
 * @param onClick Acción que navega al asistente.
 */
@Composable
fun AssistantButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = LocalDevicersColors.current
    FloatingActionButton(
        onClick = onClick,
        modifier = modifier.testTag("assistant_button"),
        containerColor = colors.primary,
        contentColor = colors.textOnPrimary,
        shape = CircleShape
    ) {
        Icon(
            painter = painterResource(R.drawable.assistant_icon),
            contentDescription = stringResource(R.string.assistant_open),
            modifier = Modifier.size(26.dp)
        )
    }
}

/** Vista previa del botón que abre el asistente. */
@Composable
@Preview(showBackground = true)
fun AssistantButtonPreview() {
    DevicersAppTheme {
        AssistantButton(onClick = {})
    }
}
