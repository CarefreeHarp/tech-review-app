package com.example.devicersapp.ui.utils.chat

import com.example.devicersapp.ui.utils.rating.RatingStars

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.foundation.Image
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.example.devicersapp.R
import com.example.devicersapp.ui.models.*
import com.example.devicersapp.ui.theme.DevicersAppTheme
import com.example.devicersapp.ui.theme.LocalDevicersColors
import com.example.devicersapp.ui.utils.profile.ProfileAvatar
import com.example.devicersapp.ui.utils.profile.asUserHandle
import java.time.ZoneId
import java.time.format.DateTimeFormatter

/** Fila compartida por la lista y el selector de reseñas; su padre decide qué ocurre al pulsarla. */
@Composable
fun ChatListItem(
    chat: ChatSummary,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true
) {
    val colors = LocalDevicersColors.current
    Surface(
        modifier = modifier.fillMaxWidth().testTag("chat_list_item").clickable(
            enabled = enabled,
            onClick = onClick
        ),
        color = colors.surface,
        shape = RoundedCornerShape(18.dp),
        border = if (chat.hasUnreadMessages) BorderStroke(
            2.dp,
            colors.primary
        ) else null
    ) {
        Row(
            Modifier.padding(16.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            if (chat.chat.deletedAccount == null) ProfileAvatar(
                avatarResId = R.drawable.no_pfp_icon,
                imageUrl = chat.participant.profileImageUrl,
                modifier = Modifier.size(52.dp),
                isVerified = chat.participant.isEmailVerified,
                isBirthday = chat.participant.isBirthdayToday
            )
            Column(
                Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Text(
                    if (chat.chat.deletedAccount != null) stringResource(R.string.chat_deleted_user)
                    else chat.participant.username.asUserHandle(),
                    color = colors.textPrimary,
                    style = MaterialTheme.typography.titleSmall,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                val date = chat.lastMessageDate
                Text(
                    if (date == null) stringResource(R.string.chat_no_messages) else stringResource(
                        R.string.chat_last_message,
                        date
                    ),
                    color = colors.textSecondary,
                    style = MaterialTheme.typography.bodySmall
                )
            }
            if (chat.hasUnreadMessages) Image(
                painterResource(R.drawable.new_notification),
                contentDescription = stringResource(R.string.chat_unread),
                colorFilter = ColorFilter.tint(colors.primaryText),
                modifier = Modifier.size(18.dp).testTag("chat_unread_${chat.chat.id}")
            )
        }
    }
}

/** Tarjeta de referencia: usa datos ya resueltos y nunca consulta Firebase durante composición. */
@Composable
fun SharedReviewCard(
    review: SharedReviewInfo?,
    modifier: Modifier = Modifier
) {
    val colors = LocalDevicersColors.current
    Column(
        modifier.fillMaxWidth().padding(8.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Text(
            stringResource(R.string.chat_shared_review),
            style = MaterialTheme.typography.labelMedium,
            color = colors.primaryText
        )
        if (review == null) Text(
            stringResource(R.string.chat_review_unavailable),
            color = colors.textSecondary,
            style = MaterialTheme.typography.bodyMedium
        )
        else {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                ProfileAvatar(
                    avatarResId = R.drawable.no_pfp_icon,
                    imageUrl = review.author?.profileImageUrl,
                    modifier = Modifier.size(28.dp),
                    isVerified = review.author?.isEmailVerified == true,
                    isBirthday = review.author?.isBirthdayToday == true
                )
                Text(
                    review.author?.username?.asUserHandle() ?: stringResource(R.string.anonymous_author),
                    color = colors.textPrimary,
                    style = MaterialTheme.typography.labelMedium
                )
            }
            Text(
                review.productName,
                color = colors.textPrimary,
                style = MaterialTheme.typography.titleSmall
            )
            RatingStars(rating = review.rating)
            review.title?.takeIf { it.isNotBlank() }?.let {
                Text(
                    it,
                    color = colors.textPrimary,
                    style = MaterialTheme.typography.bodyMedium
                )
            }
        }
    }
}

/** Previsualiza la tarjeta sin descargar una reseña. */
@Preview(showBackground = true)
@Composable
private fun SharedReviewCardPreview() {
    DevicersAppTheme { SharedReviewCard(null) }
}

/** Previsualiza una conversación sin requerir autenticación. */
@Preview(showBackground = true)
@Composable
private fun ChatListItemPreview() {
    DevicersAppTheme {
        ChatListItem(
            ChatSummary(
                ChatInfo(
                    "1_2",
                    1,
                    2,
                    null,
                    null,
                    null,
                    null
                ),
                UserSummary(
                    2,
                    "devicers",
                    null,
                    null
                )
            ),
            {})
    }
}
