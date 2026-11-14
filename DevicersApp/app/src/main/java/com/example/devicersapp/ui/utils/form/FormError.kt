package com.example.devicersapp.ui.utils.form

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.example.devicersapp.R
import com.example.devicersapp.ui.theme.DevicersAppTheme
import com.example.devicersapp.ui.theme.LocalDevicersColors

/** Muestra un mensaje de error en un contenedor reutilizable. */
@Composable
fun FormError(
    messages: List<String>,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .background(
                color = LocalDevicersColors.current.surfaceSecondary,
                shape = RoundedCornerShape(12.dp)
            )
            .border(
                width = 1.dp,
                color = LocalDevicersColors.current.error,
                shape = RoundedCornerShape(12.dp)
            )
            .padding(14.dp)
    ) {
        messages.forEach { message ->
            Text(
                text = if (messages.size > 1) "• $message" else message,
                style = MaterialTheme.typography.bodyMedium,
                color = LocalDevicersColors.current.error
            )
        }
    }
}

/** Muestra una vista previa del mensaje de error. */
@Composable
@Preview(showBackground = true)
fun FormErrorPreview() {
    DevicersAppTheme {
        FormError(
            messages = listOf(stringResource(R.string.access_authentication_error_preview))
        )
    }
}
