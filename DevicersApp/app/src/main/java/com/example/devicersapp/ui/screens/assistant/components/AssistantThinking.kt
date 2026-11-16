package com.example.devicersapp.ui.screens.assistant.components

import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import com.example.devicersapp.R
import com.example.devicersapp.ui.theme.CardMetadataText
import com.example.devicersapp.ui.theme.DevicersAppTheme
import com.example.devicersapp.ui.theme.LocalDevicersColors

/** Texto pequeño que se muestra en el chat mientras Gemini responde. */
@Composable
fun AssistantThinking(modifier: Modifier = Modifier) {
    Text(
        text = stringResource(R.string.assistant_thinking),
        modifier = modifier.testTag("assistant_loading"),
        color = LocalDevicersColors.current.textSecondary,
        style = CardMetadataText
    )
}

/** Vista previa del aviso de espera del asistente. */
@Composable
@Preview(showBackground = true)
fun AssistantThinkingPreview() {
    DevicersAppTheme {
        AssistantThinking()
    }
}
