package com.example.devicersapp.ui.screens.own_profile.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.example.devicersapp.R
import com.example.devicersapp.ui.theme.DevicersAppTheme
import com.example.devicersapp.ui.theme.LocalDevicersColors

/**
 * Avisa en el perfil propio que el correo aún no está verificado y ofrece reenviar el enlace
 * o comprobar de nuevo si ya se verificó.
 *
 * @param isSending Indica si el correo se está enviando; cambia el texto de la acción de reenvío.
 * @param message Confirmación del envío o error ya resuelto, o null si no hay resultado que mostrar.
 * @param isError Indica si [message] es un error para mostrarlo con el color correspondiente.
 * @param onResendClick Solicita reenviar el correo de verificación.
 * @param onCheckClick Vuelve a consultar si el usuario ya pulsó el enlace.
 * @param modifier Modificador aplicado a la tarjeta del aviso.
 */
@Composable
fun EmailVerificationNotice(
    isSending: Boolean,
    message: String?,
    isError: Boolean,
    onResendClick: () -> Unit,
    onCheckClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = LocalDevicersColors.current

    Column(
        modifier = modifier
            .fillMaxWidth()
            .background(
                color = colors.surface,
                shape = RoundedCornerShape(16.dp)
            )
            .border(
                width = 1.dp,
                color = colors.border,
                shape = RoundedCornerShape(16.dp)
            )
            .padding(
                start = 16.dp,
                end = 8.dp,
                top = 14.dp,
                bottom = 4.dp
            )
            .testTag("email_verification_notice")
    ) {
        Text(
            text = stringResource(R.string.email_verification_pending_title),
            style = MaterialTheme.typography.titleSmall,
            color = colors.textPrimary
        )
        Text(
            text = stringResource(R.string.email_verification_pending_description),
            // El margen derecho compensa el padding reducido que necesitan los botones de texto.
            modifier = Modifier.padding(
                top = 4.dp,
                end = 8.dp
            ),
            style = MaterialTheme.typography.bodySmall,
            color = colors.textSecondary
        )
        if (message != null) {
            Text(
                text = message,
                modifier = Modifier.padding(
                    top = 8.dp,
                    end = 8.dp
                ),
                style = MaterialTheme.typography.bodySmall,
                color = if (isError) colors.error else colors.textPrimary
            )
        }
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.End
        ) {
            TextButton(onClick = onCheckClick) {
                Text(
                    text = stringResource(R.string.email_verification_check),
                    color = colors.textSecondary,
                    fontWeight = FontWeight.Medium
                )
            }
            TextButton(
                onClick = onResendClick,
                modifier = Modifier.testTag("email_verification_resend")
            ) {
                Text(
                    text = stringResource(
                        if (isSending) R.string.email_verification_sending else R.string.email_verification_resend
                    ),
                    color = colors.primaryText,
                    fontWeight = FontWeight.Medium
                )
            }
        }
    }
}

/** Vista previa del aviso tras reenviar el correo. */
@Composable
@Preview(showBackground = true)
fun EmailVerificationNoticePreview() {
    DevicersAppTheme {
        EmailVerificationNotice(
            isSending = false,
            message = stringResource(R.string.email_verification_sent),
            isError = false,
            onResendClick = {},
            onCheckClick = {}
        )
    }
}
