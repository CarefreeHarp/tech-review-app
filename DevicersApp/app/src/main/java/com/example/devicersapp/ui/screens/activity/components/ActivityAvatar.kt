package com.example.devicersapp.ui.screens.activity.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.example.devicersapp.R
import com.example.devicersapp.ui.screens.activity.ActivityState
import com.example.devicersapp.ui.models.ActivityType
import com.example.devicersapp.ui.theme.DevicersAppTheme
import com.example.devicersapp.ui.theme.LocalDevicersColors
import com.example.devicersapp.ui.utils.profile.ProfileAvatar

/**
 * Muestra el avatar del autor con la insignia que identifica el tipo de evento.
 *
 * Cada tipo de actividad tiene su propio color e ícono, de modo que el evento se reconozca
 * de un vistazo sin necesidad de leer el texto de la tarjeta.
 *
 * @param avatarResId Imagen de perfil del autor del evento.
 * @param type Tipo de evento que determina el color y el ícono de la insignia.
 * @param modifier Modificador aplicado al conjunto de avatar e insignia.
 * @param profileId Identificador original del perfil al que conduce el avatar.
 * @param userId Identificador del autor para resolver la foto de la sesión actual.
 * @param ringColor Color del anillo que separa la insignia de la superficie que hay detrás.
 * @param imageUrl URL de la foto del autor obtenida desde Firestore.
 * @param isVerified Muestra la palomita de correo verificado del autor.
 * @param isBirthday Muestra la torta si hoy es el cumpleaños del autor.
 */
@Composable
fun ActivityAvatar(
    avatarResId: Int,
    type: ActivityType,
    modifier: Modifier = Modifier,
    ringColor: Color? = null,
    userId: Int? = null,
    profileId: String? = userId?.toString(),
    onProfileClick: (String) -> Unit = {},
    imageUrl: String? = null,
    state: ActivityState = ActivityState(),
    isVerified: Boolean = false,
    isBirthday: Boolean = false
) {
    val colors = LocalDevicersColors.current
    val scale = state.cardScale
    val badgeColor = when (type) {
        ActivityType.SUPERLIKE_PURCHASE -> colors.likeBadge
        ActivityType.LIKE -> colors.likeBadge
        ActivityType.DISLIKE -> colors.likeBadge
        ActivityType.COMMENT -> colors.commentBadge
        ActivityType.FOLLOW,
        ActivityType.FOLLOW_REQUEST,
        ActivityType.FOLLOW_REQUEST_ACCEPTED -> colors.followBadge
    }
    val badgeIconResId = when (type) {
        ActivityType.SUPERLIKE_PURCHASE -> R.drawable.rating_star
        ActivityType.LIKE -> R.drawable.like_icon
        ActivityType.DISLIKE -> R.drawable.dislike_icon
        ActivityType.COMMENT -> R.drawable.comment_icon
        ActivityType.FOLLOW,
        ActivityType.FOLLOW_REQUEST,
        ActivityType.FOLLOW_REQUEST_ACCEPTED -> R.drawable.profile_icon
    }
    val badgeDescriptionResId = when (type) {
        ActivityType.SUPERLIKE_PURCHASE -> R.string.superlike_title
        ActivityType.LIKE -> R.string.activity_badge_like
        ActivityType.DISLIKE -> R.string.activity_badge_like
        ActivityType.COMMENT -> R.string.activity_badge_comment
        ActivityType.FOLLOW -> R.string.activity_badge_follow
        ActivityType.FOLLOW_REQUEST -> R.string.activity_badge_follow_request
        ActivityType.FOLLOW_REQUEST_ACCEPTED -> R.string.activity_badge_request_accepted
    }
    Box(modifier = modifier.size((62.dp * scale))) {
        ProfileAvatar(
            onProfileClick = onProfileClick,
            avatarResId = avatarResId,
            imageUrl = imageUrl,
            userId = userId,
            profileId = profileId,
            modifier = Modifier
                .size((52.dp * scale))
                .align(Alignment.TopStart),
            isVerified = isVerified,
            // La esquina inferior ya la ocupa la insignia del tipo de evento.
            verifiedBadgeAlignment = Alignment.TopEnd,
            isBirthday = isBirthday,
            // Con la palomita arriba a la derecha, la única esquina libre es la superior izquierda.
            birthdayBadgeAlignment = Alignment.TopStart
        )
        Box(
            modifier = Modifier
                .size((26.dp * scale))
                .align(Alignment.BottomEnd)
                .background(
                    badgeColor,
                    CircleShape
                )
                // El anillo del color de la superficie separa la insignia del avatar.
                .border(
                    (2.dp * scale),
                    ringColor ?: colors.surface,
                    CircleShape
                )
                .padding((5.dp * scale)),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                painter = painterResource(badgeIconResId),
                contentDescription = stringResource(badgeDescriptionResId),
                tint = colors.textOnPrimary,
                modifier = Modifier.size((13.dp * scale))
            )
        }
    }
}

/** Muestra una vista previa del avatar con insignia de reacción. */
@Composable
@Preview(showBackground = true)
fun ActivityAvatarPreview() {
    DevicersAppTheme {
        ActivityAvatar(
            avatarResId = R.drawable.no_pfp_icon,
            type = ActivityType.LIKE,
            modifier = Modifier.padding(16.dp)
        )
    }
}
