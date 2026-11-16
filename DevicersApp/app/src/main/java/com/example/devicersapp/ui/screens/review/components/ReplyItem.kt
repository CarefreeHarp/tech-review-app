package com.example.devicersapp.ui.screens.review.components


import com.example.devicersapp.ui.utils.profile.asUserHandle
import androidx.compose.foundation.clickable

import com.example.devicersapp.ui.theme.LocalDevicersColors

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material3.IconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.devicersapp.R
import com.example.devicersapp.ui.models.ReplyContent
import com.example.devicersapp.ui.theme.CardHighlightText
import com.example.devicersapp.ui.theme.CardMetadataText
import com.example.devicersapp.ui.theme.DevicersAppTheme
import com.example.devicersapp.ui.utils.profile.ProfileAvatar

/** Diámetro del avatar de una respuesta, compartido con el conector para alinear sus trazos. */
val ReplyAvatarSize: Dp = 34.dp

/**
 * Muestra una respuesta del hilo con su avatar, su autor, su contenido y su acción.
 *
 * Cuando la respuesta contesta a otra, aparece sangrada y conectada por las líneas del hilo.
 *
 * La separación con la siguiente respuesta se aplica dentro de la propia respuesta, en vez de
 * como un espacio externo, porque las líneas del hilo deben atravesarla sin interrumpirse.
 *
 * @param reply Información de la respuesta, incluido su nivel dentro del hilo.
 * @param modifier Modificador aplicado a la respuesta.
 * @param passThroughLevels Niveles superiores cuya línea debe atravesar esta respuesta.
 * @param hasNestedReply Indica si de esta respuesta cuelga al menos una contestación.
 * @param bottomSpacing Espacio que separa esta respuesta de la siguiente.
 * @param onReplyClick Acción solicitada al tocar "Responder" para contestar esta respuesta.
 * @param replyEnabled Permite tocar "Responder"; se desactiva mientras se publica otra respuesta.
 * @param onDeleteClick Acción solicitada al tocar "Eliminar"; solo se ofrece en comentarios propios.
 * @param deleteEnabled Permite tocar "Eliminar"; se desactiva mientras se retira otro comentario.
 *
 * Un comentario retirado que conserva respuestas se dibuja como marcador: sin autor, fecha ni acciones,
 * pero con su sitio en el hilo para que las respuestas sigan conectadas a él.
 */
@Composable
fun ReplyItem(
    reply: ReplyContent,
    modifier: Modifier = Modifier,
    passThroughLevels: Set<Int> = emptySet(),
    hasNestedReply: Boolean = false,
    bottomSpacing: Dp = 0.dp,
    onProfileClick: (String) -> Unit = {},
    onLikeClick: () -> Unit = {},
    likeEnabled: Boolean = true,
    onReplyClick: () -> Unit = {},
    replyEnabled: Boolean = true,
    onDeleteClick: () -> Unit = {},
    deleteEnabled: Boolean = true
) {
    val colors = LocalDevicersColors.current

    Box(
        // La altura intrínseca deja que el conector abarque exactamente lo que ocupa la respuesta.
        modifier = modifier
            .fillMaxWidth()
            .height(IntrinsicSize.Min)
    ) {
        ReplyThreadConnector(
            depth = reply.depth,
            passThroughLevels = passThroughLevels,
            hasNestedReply = hasNestedReply,
            avatarSize = ReplyAvatarSize,
            modifier = Modifier.matchParentSize()
        )

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(bottom = bottomSpacing)
        ) {
            // La sangría deja libre el espacio por el que bajan las líneas del hilo.
            Spacer(Modifier.width(ReplyThreadIndent * reply.depth))

            if (reply.isDeleted) {
                // El marcador usa el avatar genérico y no enlaza al perfil de quien lo escribió.
                ProfileAvatar(
                    avatarResId = R.drawable.no_pfp_icon,
                    modifier = Modifier.size(ReplyAvatarSize)
                )
                Spacer(Modifier.width(12.dp))
                Text(
                    text = stringResource(R.string.review_comment_deleted),
                    style = MaterialTheme.typography.bodyMedium,
                    fontStyle = FontStyle.Italic,
                    color = colors.textSecondary,
                    modifier = Modifier
                        .weight(1f)
                        .align(Alignment.CenterVertically)
                )
                return@Row
            }

            if (reply.authorId.isNotBlank()) ProfileAvatar(
                onProfileClick = onProfileClick,
                avatarResId = R.drawable.no_pfp_icon,
                imageUrl = reply.authorImageUrl,
                userId = reply.authorId.toIntOrNull(),
                profileId = reply.authorId,
                modifier = Modifier.size(ReplyAvatarSize),
                isVerified = reply.authorIsVerified,
                isBirthday = reply.authorIsBirthday
            )

            Spacer(Modifier.width(12.dp))

            Column(modifier = Modifier.weight(1f)) {
                Text(
                    modifier = if (reply.authorId.isNotBlank()) Modifier.clickable { onProfileClick(reply.authorId) } else Modifier,
                    text = reply.authorName?.asUserHandle() ?: stringResource(R.string.anonymous_author),
                    style = CardHighlightText,
                    color = colors.textPrimary
                )
                val timeAgo = reply.createdAtMillis?.let {
                    android.text.format.DateUtils.getRelativeTimeSpanString(
                        it,
                        System.currentTimeMillis(),
                        android.text.format.DateUtils.MINUTE_IN_MILLIS
                    ).toString()
                } ?: if (reply.body == null) stringResource(reply.timeAgoResId) else null
                if (timeAgo != null) {
                    Text(
                        text = timeAgo,
                        style = CardMetadataText,
                        color = colors.textSecondary
                    )
                }

                Spacer(Modifier.height(8.dp))
                Text(
                    text = reply.body ?: stringResource(reply.textResId),
                    style = MaterialTheme.typography.bodyMedium,
                    color = colors.textSecondary
                )
                Spacer(Modifier.height(8.dp))
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    IconButton(
                        onClick = onLikeClick,
                        enabled = likeEnabled,
                        modifier = Modifier.size(40.dp).testTag("comment_like_${reply.id}")
                    ) {
                        Icon(
                            painter = painterResource(R.drawable.like_icon),
                            contentDescription = stringResource(if (reply.isLiked) R.string.review_action_unlike else R.string.review_action_like),
                            modifier = Modifier.size(17.dp),
                            tint = if (reply.isLiked) colors.likeBadge else colors.textSecondary
                        )
                    }
                    Text(
                        text = reply.likes.toString(),
                        modifier = Modifier.testTag("comment_likes_${reply.id}"),
                        style = CardMetadataText,
                        color = colors.textSecondary
                    )
                    Text(
                        text = stringResource(R.string.review_reply_action),
                        style = CardMetadataText,
                        color = colors.primaryText,
                        // El relleno amplía el área táctil sin cambiar el tamaño visible del texto.
                        modifier = Modifier
                            .clickable(enabled = replyEnabled, role = Role.Button, onClick = onReplyClick)
                            .padding(horizontal = 4.dp, vertical = 8.dp)
                    )
                    if (reply.canDelete) {
                        Text(
                            text = stringResource(R.string.review_comment_delete_action),
                            style = CardMetadataText,
                            // Se distingue de "Responder" por ser una acción destructiva.
                            color = colors.error,
                            modifier = Modifier
                                .clickable(enabled = deleteEnabled, role = Role.Button, onClick = onDeleteClick)
                                .padding(horizontal = 4.dp, vertical = 8.dp)
                                .testTag("comment_delete_${reply.id}")
                        )
                    }
                }
            }
        }
    }
}

/** Muestra una vista previa de una respuesta anidada que además tiene contestación. */
@Composable
@Preview(showBackground = true)
fun ReplyItemPreview() {
    DevicersAppTheme {
        ReplyItem(
            ReplyContent(
                authorId = "reply_two",
                timeAgoResId = R.string.review_reply_time,
                textResId = R.string.review_reply_text_two,
                depth = 1
            ),
            modifier = Modifier.padding(16.dp),
            passThroughLevels = setOf(0),
            hasNestedReply = true,
            bottomSpacing = 12.dp
        )
    }
}

/** Muestra una vista previa del marcador de un comentario eliminado que conserva respuestas. */
@Composable
@Preview(showBackground = true)
fun ReplyItemDeletedPreview() {
    DevicersAppTheme {
        ReplyItem(
            ReplyContent(
                authorId = "reply_one",
                timeAgoResId = R.string.review_reply_time,
                textResId = R.string.review_reply_text_one,
                isDeleted = true
            ),
            modifier = Modifier.padding(16.dp),
            hasNestedReply = true,
            bottomSpacing = 12.dp
        )
    }
}
