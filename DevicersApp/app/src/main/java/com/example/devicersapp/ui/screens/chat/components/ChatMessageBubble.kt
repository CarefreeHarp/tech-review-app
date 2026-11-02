package com.example.devicersapp.ui.screens.chat.components

import androidx.compose.foundation.BorderStroke
import java.time.Instant

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import coil3.compose.SubcomposeAsyncImage
import com.example.devicersapp.R
import com.example.devicersapp.ui.models.*
import com.example.devicersapp.ui.theme.DevicersAppTheme
import com.example.devicersapp.ui.theme.LocalDevicersColors
import com.example.devicersapp.ui.utils.chat.SharedReviewCard

/** Burbuja alineada por autor con contenido resuelto, hora, like del destinatario y última lectura. */
@Composable
fun ChatMessageBubble(
    content: ChatMessageContent,
    onDoubleTap: () -> Unit,
    onRemoveLike: () -> Unit,
    onReview: (Int) -> Unit,
    modifier: Modifier = Modifier,
    likeEnabled: Boolean = true
) {
    val colors = LocalDevicersColors.current
    Column(
        modifier.fillMaxWidth().padding(bottom = 8.dp).testTag("chat_message_${content.message.key}"),
        horizontalAlignment = if (content.isOwn) Alignment.End else Alignment.Start
    ) {
        // Ambas burbujas son tarjetas de superficie; la posición y el borde identifican al remitente.
        Surface(
            color = colors.surface,
            shape = RoundedCornerShape(18.dp),
            border = BorderStroke(
                1.dp,
                if (content.isOwn) colors.primaryText else colors.border
            ),
            modifier = Modifier.widthIn(max = 300.dp).combinedClickable(
                enabled = !content.isOwn || content.sharedReview != null,
                onClick = { content.sharedReview?.let { onReview(it.id) } },
                onDoubleClick = { if (likeEnabled && !content.isOwn) onDoubleTap() }
            ).testTag("chat_bubble_${content.message.key}")) {
            Column(
                Modifier.padding(12.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                if (content.contentFailed) Text(
                    stringResource(R.string.chat_content_error),
                    color = colors.error,
                    style = MaterialTheme.typography.bodySmall
                )
                else when (content.message.type) {
                    ChatMessageType.TEXT -> Text(
                        content.message.text.orEmpty(),
                        style = MaterialTheme.typography.bodyMedium,
                        color = colors.textPrimary
                    )

                    ChatMessageType.IMAGE -> {
                        SubcomposeAsyncImage(
                            model = content.imageUrl,
                            contentDescription = stringResource(R.string.chat_photo),
                            contentScale = ContentScale.Fit,
                            loading = {
                                CircularProgressIndicator(
                                    Modifier.size(24.dp),
                                    color = colors.primaryText
                                )
                            },
                            error = {
                                Text(
                                    stringResource(R.string.chat_photo_error),
                                    color = colors.error,
                                    style = MaterialTheme.typography.bodySmall
                                )
                            },
                            modifier = Modifier.fillMaxWidth().heightIn(
                                min = 100.dp,
                                max = 260.dp
                            )
                        )
                        content.message.text?.takeIf { it.isNotBlank() }?.let { caption ->
                            Text(
                                caption,
                                style = MaterialTheme.typography.bodyMedium,
                                color = colors.textPrimary
                            )
                        }
                    }

                    ChatMessageType.REVIEW -> SharedReviewCard(content.sharedReview)
                }
                Text(
                    content.timeLabel,
                    style = MaterialTheme.typography.labelSmall,
                    color = colors.textSecondary
                )
            }
        }
        // No hay botón previo de reacción. El corazón aparece únicamente tras el like del destinatario.
        if (content.message.isLiked) {
            if (content.isOwn) Icon(
                painterResource(R.drawable.like_icon),
                stringResource(R.string.chat_liked),
                tint = colors.primaryText,
                modifier = Modifier.padding(top = 6.dp).size(18.dp)
            )
            else IconButton(
                onClick = onRemoveLike,
                enabled = likeEnabled,
                modifier = Modifier.size(40.dp).testTag("chat_like_${content.message.key}")
            ) {
                Icon(
                    painterResource(R.drawable.like_icon),
                    stringResource(R.string.chat_remove_like),
                    tint = colors.primaryText,
                    modifier = Modifier.size(18.dp)
                )
            }
        }
        if (content.isSeenMarker) Text(
            stringResource(R.string.chat_seen),
            color = colors.textSecondary,
            style = MaterialTheme.typography.labelSmall,
            modifier = Modifier.padding(top = 8.dp)
        )
    }
}

/** Previsualiza la burbuja sin un mensaje remoto ni datos de muestra en producción. */
@Preview(showBackground = true)
@Composable
private fun ChatMessageBubblePreview() {
    DevicersAppTheme {
        ChatMessageBubble(
            ChatMessageContent(
            ChatMessageInfo(
                1,
                1,
                ChatMessageType.TEXT,
                Instant.EPOCH,
                false,
                text = stringResource(R.string.chat_input_hint)
            ),
            true,
            ""
        ),
            {},
            {},
            {})
    }
}
