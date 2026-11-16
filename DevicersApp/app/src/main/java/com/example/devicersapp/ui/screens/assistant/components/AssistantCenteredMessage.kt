package com.example.devicersapp.ui.screens.assistant.components

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.example.devicersapp.R
import com.example.devicersapp.ui.theme.DevicersAppTheme
import com.example.devicersapp.ui.theme.LocalDevicersColors

/**
 * Aviso centrado que ocupa todo el espacio del asistente, por ejemplo cuando falta la clave de Gemini.
 *
 * @param text Mensaje ya traducido que se muestra.
 */
@Composable
fun AssistantCenteredMessage(
    text: String,
    modifier: Modifier = Modifier
) {
    Box(modifier.fillMaxSize().padding(32.dp), contentAlignment = Alignment.Center) {
        Text(text, color = LocalDevicersColors.current.textSecondary, style = MaterialTheme.typography.bodyMedium)
    }
}

/** Vista previa del aviso que aparece cuando no hay clave de Gemini configurada. */
@Composable
@Preview(showBackground = true)
fun AssistantCenteredMessagePreview() {
    DevicersAppTheme {
        AssistantCenteredMessage(text = stringResource(R.string.product_ai_summary_missing_api_key))
    }
}
