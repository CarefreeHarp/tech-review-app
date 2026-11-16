package com.example.devicersapp.ui.screens.activity.components


import com.example.devicersapp.ui.utils.profile.asUserHandle
import android.content.res.Resources
import com.example.devicersapp.ui.theme.LocalDevicersColors

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.example.devicersapp.R
import com.example.devicersapp.ui.models.ActivityContent
import com.example.devicersapp.ui.models.ActivityType
import com.example.devicersapp.ui.theme.DevicersAppTheme
import com.example.devicersapp.ui.theme.SearchControlText
import com.example.devicersapp.ui.theme.scaledForActivityCard
import com.example.devicersapp.ui.screens.activity.ActivityState
import androidx.compose.material3.OutlinedButton

private const val MINUTE_IN_MILLIS = 60_000L
private const val HOUR_IN_MILLIS = 60 * MINUTE_IN_MILLIS
private const val DAY_IN_MILLIS = 24 * HOUR_IN_MILLIS

/**
 * Muestra un evento de actividad con su insignia, su descripción y una acción opcional de seguimiento.
 *
 * @param activity Información visible del evento.
 * @param isFollowed Indica si el autor del evento ya ha sido seguido.
 * @param onFollow Solicita cambiar el estado de seguimiento del autor.
 * @param onClick Acción solicitada al abrir el contenido relacionado con la notificación.
 * @param modifier Modificador aplicado a la tarjeta.
 * @param isHighlighted Indica si el evento se dibuja como tarjeta elevada en vez de sobre el fondo.
 * @param profileImageUrl Foto vigente del autor consultada en Firestore por el ViewModel.
 * @param followEnabled Permite cambiar la relación cuando no hay una escritura pendiente.
 */
@Composable
fun ActivityCard(
    activity: ActivityContent,
    isFollowed: Boolean,
    onFollow: () -> Unit,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    isHighlighted: Boolean = false,
    onProfileClick: (String) -> Unit = {},
    profileImageUrl: String? = null,
    actorName: String = "",
    productName: String? = null,
    followEnabled: Boolean = true,
    state: ActivityState = ActivityState(),
    isActorVerified: Boolean = false,
    isActorBirthday: Boolean = false,
    requestPending: Boolean = false,
    requestActionEnabled: Boolean = true,
    onAcceptRequest: () -> Unit = {},
    onRejectRequest: () -> Unit = {}

) {
    val colors = LocalDevicersColors.current
    val scale = state.cardScale
    // El tiempo se deriva al renderizar para evitar guardar textos como "Hace 5 m" en los datos.
    val elapsedTime = formatElapsedTime(
        LocalContext.current.resources,
        activity.time
    )

    // Solo la actividad más reciente se eleva sobre una tarjeta; la anterior descansa en el fondo.
    val containerModifier = if (isHighlighted) {
        Modifier
            .shadow(
                elevation = (4.dp * scale),
                shape = RoundedCornerShape((18.dp * scale))
            )
            .background(
                colors.surface,
                RoundedCornerShape((18.dp * scale))
            )
            .padding(
                horizontal = (16.dp * scale),
                vertical = (18.dp * scale)
            )
    } else {
        Modifier.padding(
            horizontal = (4.dp * scale),
            vertical = (10.dp * scale)
        )
    }

    Row(
        modifier = modifier
            .fillMaxWidth()
            .clickable(enabled = activity.type != ActivityType.SUPERLIKE_PURCHASE, onClick = onClick)
            .then(containerModifier),
        verticalAlignment = Alignment.CenterVertically
    ) {
        ActivityAvatar(
            onProfileClick = onProfileClick,
            avatarResId = R.drawable.no_pfp_icon,
            imageUrl = profileImageUrl,
            userId = activity.actorProfileId.toIntOrNull(),
            profileId = activity.actorProfileId,
            type = activity.type,
            state = state,
            ringColor = if (isHighlighted) colors.surface else colors.background,
            isVerified = isActorVerified,
            isBirthday = isActorBirthday
        )

        Spacer(modifier = Modifier.width((16.dp * scale)))

        Column(modifier = Modifier.weight(1f)) {
            if (activity.type != ActivityType.SUPERLIKE_PURCHASE) {
                Text(
                    modifier = Modifier.clickable { onProfileClick(activity.actorProfileId) },
                    text = (actorName).asUserHandle(),
                    style = MaterialTheme.typography.titleSmall.scaledForActivityCard(scale),
                    color = colors.textPrimary
                )
                Spacer(modifier = Modifier.height((3.dp * scale)))
            }
            Text(
                text = stringResource(activity.actionResId),
                style = MaterialTheme.typography.bodyMedium.scaledForActivityCard(scale),
                color = colors.textPrimary
            )
            Spacer(modifier = Modifier.height((5.dp * scale)))
            // El detalle y la antigüedad comparten una sola línea de metadata.
            Text(
                text = productName?.takeIf { it.isNotBlank() }
                    ?.let {
                        stringResource(
                            R.string.activity_detail_format,
                            it,
                            elapsedTime
                        )
                    }
                    ?: stringResource(
                        R.string.activity_time_ago,
                        elapsedTime
                    ),
                style = MaterialTheme.typography.bodySmall.scaledForActivityCard(scale),
                color = colors.textSecondary
            )

            if (
                activity.type == ActivityType.FOLLOW_REQUEST &&
                requestPending
            ) {
                Spacer(
                    modifier = Modifier.height(12.dp * scale)
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(
                        8.dp * scale
                    )
                ) {
                    Button(
                        onClick = onAcceptRequest,
                        enabled = requestActionEnabled,
                        modifier = Modifier.weight(1f),
                        shape = RoundedCornerShape(12.dp * scale),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = colors.primary,
                            contentColor = colors.textOnPrimary
                        ),
                        contentPadding = PaddingValues(
                            horizontal = 8.dp * scale,
                            vertical = 8.dp * scale
                        )
                    ) {
                        Text(
                            text = stringResource(
                                R.string.activity_request_accept
                            ),
                            maxLines = 1,
                            style = MaterialTheme.typography.labelMedium
                                .scaledForActivityCard(scale)
                        )
                    }

                    OutlinedButton(
                        onClick = onRejectRequest,
                        enabled = requestActionEnabled,
                        modifier = Modifier.weight(1f),
                        shape = RoundedCornerShape(12.dp * scale),
                        contentPadding = PaddingValues(
                            horizontal = 8.dp * scale,
                            vertical = 8.dp * scale
                        )
                    ) {
                        Text(
                            text = stringResource(
                                R.string.activity_request_reject
                            ),
                            maxLines = 1,
                            style = MaterialTheme.typography.labelMedium
                                .scaledForActivityCard(scale)
                        )
                    }
                }
            }

        }

        if (activity.showFollowAction) {
            Spacer(modifier = Modifier.width((12.dp * scale)))
            Button(
                onClick = onFollow,
                enabled = followEnabled,
                modifier = Modifier.height((42.dp * scale)),
                shape = RoundedCornerShape(percent = 50),
                colors = ButtonDefaults.buttonColors(
                    // Ya seguido, el botón invierte sus colores: acento sobre fondo crema.
                    containerColor = if (isFollowed) colors.background else colors.primary,
                    contentColor = if (isFollowed) colors.primaryText else colors.textOnPrimary
                ),
                border = if (isFollowed) BorderStroke(
                    (1.dp * scale),
                    colors.primaryText
                ) else null,
                contentPadding = PaddingValues(horizontal = (20.dp * scale))
            ) {
                Text(
                    text = stringResource(
                        if (isFollowed) R.string.activity_following else R.string.activity_follow
                    ),
                    style = SearchControlText.scaledForActivityCard(scale),
                    fontWeight = FontWeight.Bold,
                    maxLines = 1
                )
            }
        }
    }
}

/**
 * Calcula el tiempo transcurrido desde la llegada de un evento en minutos, horas o días.
 *
 * @param resources Recursos usados para resolver la unidad de tiempo.
 * @param time Instante de llegada del evento en milisegundos desde época Unix.
 * @return Texto compacto con la unidad más apropiada, como `5 m`, `1 h` o `3 d`.
 */
private fun formatElapsedTime(
    resources: Resources,
    time: Long
): String {
    val elapsedMillis = (System.currentTimeMillis() - time).coerceAtLeast(0L)
    return when {
        elapsedMillis < HOUR_IN_MILLIS -> resources.getString(
            R.string.activity_elapsed_minutes,
            (elapsedMillis / MINUTE_IN_MILLIS).coerceAtLeast(1L)
        )

        elapsedMillis < DAY_IN_MILLIS -> resources.getString(
            R.string.activity_elapsed_hours,
            elapsedMillis / HOUR_IN_MILLIS
        )

        else -> resources.getString(
            R.string.activity_elapsed_days,
            elapsedMillis / DAY_IN_MILLIS
        )
    }
}

/** Muestra una vista previa de un evento que permite seguir a su autor. */
@Composable
@Preview(showBackground = true)
fun ActivityCardPreview() {
    DevicersAppTheme {
        ActivityCard(
            activity = ActivityContent(
                id = "preview",
                type = ActivityType.FOLLOW,
                actorProfileId = "3",
                actionResId = R.string.activity_action_followed,
                targetProfileId = "3",
                time = System.currentTimeMillis() - DAY_IN_MILLIS,
                showFollowAction = true
            ),
            isFollowed = false,
            onFollow = {},
            onClick = {},
            modifier = Modifier.padding(16.dp),
            isHighlighted = true
        )
    }
}
