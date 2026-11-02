package com.example.devicersapp.ui.utils.chat

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.example.devicersapp.R
import com.example.devicersapp.ui.models.ReviewShareState
import com.example.devicersapp.ui.theme.DevicersAppTheme
import com.example.devicersapp.ui.theme.LocalDevicersColors

/**
 * Panel inferior animado compartido por Home y Review. El estado pertenece al ViewModel anfitrión;
 * el SheetState solo controla la presentación y la animación propias del componente Material.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ReviewShareSheet(
    state: ReviewShareState,
    onDismiss: () -> Unit,
    onSelectChat: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    if (state.reviewId == null) return
    val colors = LocalDevicersColors.current
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        modifier = modifier,
        containerColor = colors.surface,
        contentColor = colors.textPrimary,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    ) {
        Column(
            Modifier.fillMaxWidth().padding(horizontal = 20.dp).padding(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Text(
                stringResource(R.string.chat_share_title),
                style = MaterialTheme.typography.titleLarge
            )
            state.error?.let {
                Text(
                    stringResource(it),
                    color = colors.error
                )
            }
            when {
                state.isLoading -> ChatListSkeleton(Modifier.heightIn(max = 440.dp))
                state.isSending -> CircularProgressIndicator(color = colors.primaryText)
                state.sentChatId != null -> Text(
                    stringResource(R.string.chat_share_sent),
                    color = colors.primaryText
                )

                state.chats.isEmpty() -> Text(
                    stringResource(R.string.chat_share_empty),
                    style = MaterialTheme.typography.bodyMedium
                )

                else -> LazyColumn(
                    Modifier.heightIn(max = 440.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    items(
                        state.chats,
                        key = { it.chat.id }) { chat ->
                        ChatListItem(
                            chat = chat,
                            onClick = { onSelectChat(chat.chat.id) },
                            enabled = !state.isSending
                        )
                    }
                }
            }
        }
    }
}

/** Comprueba la presentación del panel vacío sin introducir otro propietario de estado. */
@Preview(showBackground = true)
@Composable
private fun ReviewShareSheetPreview() {
    DevicersAppTheme {
        ReviewShareSheet(
            ReviewShareState(reviewId = 1),
            {},
            {})
    }
}
