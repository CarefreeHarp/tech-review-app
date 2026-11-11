package com.example.devicersapp.ui.screens.forgot_password.components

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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.example.devicersapp.R
import com.example.devicersapp.ui.theme.DevicersAppTheme
import com.example.devicersapp.ui.theme.LocalDevicersColors

/**
 * Muestra el resultado de la solicitud de recuperación: la confirmación del envío o un error.
 *
 * @param message Texto ya resuelto que se muestra dentro del recuadro.
 * @param isError Indica si el mensaje es un error; cambia el color del borde y del texto.
 * @param modifier Modificador aplicado al recuadro del mensaje.
 */
@Composable
fun ForgotPasswordMessage(
    message: String,
    isError: Boolean,
    modifier: Modifier = Modifier
) {
    val colors = LocalDevicersColors.current
    // La confirmación usa el color primario para diferenciarse visualmente de un error.
    val accentColor = if (isError) colors.error else colors.primary

    Column(
        modifier = modifier
            .fillMaxWidth()
            .background(
                color = colors.surfaceSecondary,
                shape = RoundedCornerShape(12.dp)
            )
            .border(
                width = 1.dp,
                color = accentColor,
                shape = RoundedCornerShape(12.dp)
            )
            .padding(14.dp)
    ) {
        Text(
            text = message,
            modifier = Modifier.testTag(if (isError) "forgot_password_error" else "forgot_password_sent"),
            style = MaterialTheme.typography.bodySmall,
            color = if (isError) colors.error else colors.textPrimary
        )
    }
}

/** Muestra una vista previa de la confirmación de envío. */
@Composable
@Preview(showBackground = true)
fun ForgotPasswordMessagePreview() {
    DevicersAppTheme {
        ForgotPasswordMessage(
            message = stringResource(R.string.forgot_password_email_sent),
            isError = false
        )
    }
}

/** Muestra una vista previa del mensaje de error. */
@Composable
@Preview(showBackground = true)
fun ForgotPasswordMessageErrorPreview() {
    DevicersAppTheme {
        ForgotPasswordMessage(
            message = stringResource(R.string.auth_error_password_reset),
            isError = true
        )
    }
}
