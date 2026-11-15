package com.example.devicersapp.ui.utils.profile

import androidx.compose.foundation.Image
import androidx.compose.foundation.clickable
import androidx.annotation.DrawableRes
import androidx.annotation.StringRes
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.ui.Alignment
import androidx.compose.ui.res.stringResource
import com.example.devicersapp.ui.theme.LocalDevicersColors
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.example.devicersapp.R
import coil3.compose.AsyncImage
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.material3.Icon
import com.example.devicersapp.ui.theme.DevicersAppTheme

/** Fracción del avatar que ocupa la insignia de verificado, para que escale con cada tamaño de foto. */
private const val VERIFIED_BADGE_FRACTION = 0.36f

/** Presenta un único prefijo @ sin mantener datos de autenticación ni estado global. */
fun String.asUserHandle(): String {
    val username = trim().trimStart('@').trim()
    return if (username.isBlank()) "" else "@$username"
}

/**
 * Muestra una imagen de perfil circular y recortada para las entidades de usuario.
 *
 * @param avatarResId Recurso local mostrado mientras se carga una foto remota.
 * @param imageUrl URL obtenida del perfil consultado; no se resuelven nombres de drawables.
 * @param modifier Modificador aplicado a la imagen de perfil.
 * @param userId Identificador del usuario al que conduce el avatar.
 * @param profileId Identificador del perfil al que conduce la foto, incluidos los perfiles locales.
 * @param onProfileClick Acción del padre al pulsar la foto; recibe el identificador del perfil.
 * @param isVerified Muestra la palomita de correo verificado sobre una esquina de la foto.
 * @param verifiedBadgeAlignment Esquina de la palomita; permite evitar otras insignias superpuestas.
 * @param isBirthday Muestra la torta de cumpleaños sobre una esquina de la foto, solo el día del cumpleaños.
 * @param birthdayBadgeAlignment Esquina de la torta; por defecto la opuesta en altura a la palomita.
 */
@Composable
fun ProfileAvatar(
    @DrawableRes avatarResId: Int,
    imageUrl: String? = null,
    modifier: Modifier = Modifier,
    userId: Int? = null,
    profileId: String? = userId?.toString(),
    onProfileClick: ((String) -> Unit)? = null,
    isVerified: Boolean = false,
    verifiedBadgeAlignment: Alignment = Alignment.BottomEnd,
    isBirthday: Boolean = false,
    birthdayBadgeAlignment: Alignment = Alignment.TopEnd
) {
    val resolvedImageUrl = imageUrl
    // El recorte circular se aplica solo a la foto para que la palomita pueda sobresalir del círculo.
    val imageModifier = Modifier.fillMaxSize().clip(CircleShape).then(
        if (!profileId.isNullOrBlank() && onProfileClick != null) {
            Modifier.clickable { onProfileClick(profileId) }
        } else Modifier
    )
    val fallbackPainter = painterResource(R.drawable.no_pfp_icon)
    val placeholderPainter = painterResource(avatarResId)
    val errorPainter = painterResource(R.drawable.pfp_error)

    Box(modifier = modifier) {
        AsyncImage(
            model = resolvedImageUrl?.takeIf { it.isNotBlank() },
            contentDescription = null,
            placeholder = placeholderPainter,
            fallback = fallbackPainter,
            error = errorPainter,
            modifier = imageModifier,
            contentScale = ContentScale.Crop
        )
        if (isVerified) {
            VerifiedBadge(
                modifier = Modifier
                    .align(verifiedBadgeAlignment)
                    .fillMaxSize(VERIFIED_BADGE_FRACTION)
            )
        }
        // Usa la misma proporción que la palomita para que ambas insignias se vean equilibradas.
        if (isBirthday) {
            BirthdayBadge(
                modifier = Modifier
                    .align(birthdayBadgeAlignment)
                    .fillMaxSize(VERIFIED_BADGE_FRACTION)
            )
        }
    }
}

/**
 * Insignia circular con una torta que indica que hoy es el cumpleaños del usuario.
 * Nunca muestra la fecha: solo aparece ese día. Su tamaño lo define el padre, como en [VerifiedBadge].
 *
 * @param modifier Modificador aplicado al círculo de la insignia.
 */
@Composable
fun BirthdayBadge(modifier: Modifier = Modifier) {
    val colors = LocalDevicersColors.current

    Box(
        modifier = modifier
            .background(
                colors.surface,
                CircleShape
            )
            // El mismo anillo que la palomita separa la insignia de la foto que tiene detrás.
            .border(
                1.5.dp,
                colors.background,
                CircleShape
            ),
        contentAlignment = Alignment.Center
    ) {
        // La torta conserva sus colores, así que se dibuja como imagen y no como ícono teñido.
        Image(
            painter = painterResource(R.drawable.birthday_badge_cake),
            contentDescription = stringResource(R.string.birthday_badge_description),
            modifier = Modifier.fillMaxSize(0.72f)
        )
    }
}

/**
 * Insignia circular con una palomita que indica que el usuario verificó su correo.
 * Su tamaño lo define el padre; [ProfileAvatar] la escala en proporción a la foto.
 *
 * @param modifier Modificador aplicado al círculo de la insignia.
 */
@Composable
fun VerifiedBadge(modifier: Modifier = Modifier) {
    val colors = LocalDevicersColors.current

    Box(
        modifier = modifier
            .background(
                colors.primary,
                CircleShape
            )
            // El anillo del color del fondo separa la insignia de la foto que tiene detrás.
            .border(
                1.5.dp,
                colors.background,
                CircleShape
            ),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            painter = painterResource(R.drawable.verified_icon),
            contentDescription = stringResource(R.string.verified_badge_description),
            tint = colors.textOnPrimary,
            modifier = Modifier.fillMaxSize(0.65f)
        )
    }
}

/** Muestra un error del perfil con la acción de reintento, sin datos de muestra. */
@Composable
fun ProfileLoadStatus(
    @StringRes errorMessageResId: Int?,
    onRetry: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = LocalDevicersColors.current
    Column(
        modifier = modifier.fillMaxSize().padding(20.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        if (errorMessageResId != null) {
            Text(
                stringResource(errorMessageResId),
                color = colors.textPrimary,
                style = MaterialTheme.typography.bodyMedium
            )
            TextButton(onClick = onRetry) {
                Text(
                    stringResource(R.string.home_feed_retry),
                    color = colors.primaryText
                )
            }
        }
    }
}

/** Muestra una vista previa de un avatar circular reutilizable. */
@Composable
@Preview(showBackground = true)
fun ProfileAvatarPreview() {
    DevicersAppTheme {
        ProfileAvatar(
            avatarResId = R.drawable.no_pfp_icon,
            modifier = Modifier.size(64.dp),
            isVerified = true,
            isBirthday = true
        )
    }
}

/** Muestra una vista previa de la insignia de correo verificado. */
@Composable
@Preview(showBackground = true)
fun VerifiedBadgePreview() {
    DevicersAppTheme {
        VerifiedBadge(modifier = Modifier.size(24.dp))
    }
}

/** Muestra una vista previa de la insignia de cumpleaños. */
@Composable
@Preview(showBackground = true)
fun BirthdayBadgePreview() {
    DevicersAppTheme {
        BirthdayBadge(modifier = Modifier.size(24.dp))
    }
}

/** Muestra el mensaje de error y el reintento del perfil. */
@Composable
@Preview(showBackground = true)
fun ProfileLoadStatusPreview() {
    ProfileLoadStatus(
        R.string.own_profile_load_error,
        onRetry = {})
}
