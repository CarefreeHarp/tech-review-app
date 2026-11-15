package com.example.devicersapp.ui.screens.home.components

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.devicersapp.R
import com.example.devicersapp.ui.theme.DevicersAppTheme
import com.example.devicersapp.ui.theme.LocalDevicersColors
import com.example.devicersapp.ui.utils.celebration.CelebrationParticles

/** Piezas de confeti que caen detrás de la tarjeta de cumpleaños. */
private val BirthdayConfetti = listOf(
    R.drawable.confetti_strip,
    R.drawable.confetti_circle,
    R.drawable.confetti_triangle,
    R.drawable.confetti_star,
    R.drawable.confetti_squiggle
)

/**
 * Felicita al usuario el día de su cumpleaños con una tarjeta centrada y confeti cayendo.
 *
 * Se muestra como diálogo de pantalla completa para que el confeti cubra todo el Home; cerrarlo con el
 * botón o con el gesto de volver avisa a la pantalla, que decide no repetirlo ese día.
 *
 * @param username Nombre de usuario que se felicita, sin la arroba.
 * @param onDismiss Acción solicitada al cerrar el saludo.
 * @param modifier Modificador aplicado al contenedor de pantalla completa.
 */
@Composable
fun BirthdayGreeting(
    username: String,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = LocalDevicersColors.current
    Dialog(
        onDismissRequest = onDismiss,
        // Sin el ancho por defecto del diálogo, el confeti puede ocupar toda la pantalla.
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Box(
            modifier = modifier
                .fillMaxSize()
                .testTag("birthday_greeting"),
            contentAlignment = Alignment.Center
        ) {
            // Se dibuja antes que la tarjeta para que el confeti pase por detrás y no tape el texto.
            CelebrationParticles(particleResIds = BirthdayConfetti)
            Column(
                modifier = Modifier
                    .padding(24.dp)
                    .widthIn(max = 360.dp)
                    .fillMaxWidth()
                    .background(
                        color = colors.surface,
                        shape = RoundedCornerShape(24.dp)
                    )
                    .padding(24.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Image(
                    painter = painterResource(R.drawable.birthday_cake),
                    contentDescription = stringResource(R.string.birthday_cake_description),
                    modifier = Modifier.size(112.dp)
                )
                Spacer(modifier = Modifier.height(16.dp))
                Text(
                    text = stringResource(
                        R.string.birthday_greeting_title,
                        username
                    ),
                    color = colors.textPrimary,
                    style = MaterialTheme.typography.headlineSmall,
                    textAlign = TextAlign.Center
                )
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = stringResource(R.string.birthday_greeting_message),
                    color = colors.textSecondary,
                    style = MaterialTheme.typography.bodyMedium,
                    textAlign = TextAlign.Center
                )
                Spacer(modifier = Modifier.height(24.dp))
                Button(
                    onClick = onDismiss,
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 48.dp)
                        .testTag("birthday_greeting_dismiss"),
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = colors.primary,
                        contentColor = colors.textOnPrimary
                    )
                ) {
                    Text(
                        text = stringResource(R.string.birthday_greeting_dismiss),
                        style = MaterialTheme.typography.labelLarge
                    )
                }
            }
        }
    }
}

/** Muestra el saludo de cumpleaños con un nombre de ejemplo. */
@Composable
@Preview(
    showBackground = true,
    heightDp = 800
)
fun BirthdayGreetingPreview() {
    DevicersAppTheme {
        BirthdayGreeting(
            username = stringResource(R.string.username_placeholder).removePrefix("@"),
            onDismiss = {}
        )
    }
}
