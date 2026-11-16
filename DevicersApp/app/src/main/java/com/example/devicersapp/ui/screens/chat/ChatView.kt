package com.example.devicersapp.ui.screens.chat

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalWindowInfo
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import com.example.devicersapp.R
import com.example.devicersapp.ui.screens.chat.components.*
import com.example.devicersapp.ui.theme.DevicersAppTheme
import com.example.devicersapp.ui.theme.LocalDevicersColors
import com.example.devicersapp.ui.utils.loading.SkeletonBlock
import com.example.devicersapp.ui.utils.profile.ProfileAvatar
import com.example.devicersapp.ui.utils.profile.asUserHandle
import kotlinx.coroutines.flow.distinctUntilChanged

/**
 * Vincula el argumento, el ciclo visible y el selector con eventos del ViewModel.
 * Un ViewModel nulo se reserva a la previsualización estática de esta vista raíz.
 */
@Composable
fun ChatView(
    chatId: String?,
    viewModel: ChatViewModel?,
    onBack: () -> Unit,
    onReview: (Int) -> Unit,
    modifier: Modifier = Modifier,
    participantId: Int? = null,
    onProfileClick: (String) -> Unit = {}
) {
    val state = viewModel?.uiState?.collectAsState()?.value ?: ChatState(isLoading = false)
    val windowWidth = with(LocalDensity.current) {
        LocalWindowInfo.current.containerSize.width.toDp()
    }
    LaunchedEffect(windowWidth) {
        viewModel?.onWindowWidthChanged(windowWidth)
    }
    val picker =
        rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { viewModel?.onPhotoSelected(it) }
    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) {
        viewModel?.onResume(
            chatId,
            participantId
        )
    }
    LifecycleEventEffect(Lifecycle.Event.ON_STOP) { viewModel?.onStop() }
    ChatViewContent(
        state,
        onBack,
        onReview,
        { viewModel?.onTextChange(it) },
        { picker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)) },
        { viewModel?.onPhotoSelected(null) },
        { viewModel?.sendMessage() },
        {
            key,
            liked ->
            viewModel?.setMessageLiked(
                key,
                liked
            )
        },
        { viewModel?.loadOlderMessages() },
        { viewModel?.onMessagesVisible(it) },
        { viewModel?.retry() },
        modifier,
        onProfileClick = onProfileClick
    )
}

/**
 * Muestra los mensajes descendentes sobre una lista invertida: el índice cero queda abajo.
 * LazyListState pertenece solo a presentación; los eventos de scroll no consultan datos directamente.
 */
@Composable
fun ChatViewContent(
    state: ChatState,
    onBack: () -> Unit,
    onReview: (Int) -> Unit,
    onTextChange: (String) -> Unit,
    onSelectPhoto: () -> Unit,
    onRemovePhoto: () -> Unit,
    onSend: () -> Unit,
    onLike: (
        String,
        Boolean
    ) -> Unit,
    onLoadOlder: () -> Unit,
    onVisible: (Set<String>) -> Unit,
    onRetry: () -> Unit,
    modifier: Modifier = Modifier,
    onProfileClick: (String) -> Unit = {}
) {
    val colors = LocalDevicersColors.current
    val listState = rememberLazyListState()
    val currentState by rememberUpdatedState(state)
    // Solo acompaña una llegada si la persona estaba al final; leer historial no pierde su posición.
    LaunchedEffect(state.messages.firstOrNull()?.message?.key) {
        if (state.messages.isNotEmpty() && listState.firstVisibleItemIndex <= 1) listState.animateScrollToItem(0)
    }
    // La observación incluye la versión de mensajes para detectar llegadas sin que el usuario se desplace.
    LaunchedEffect(listState) {
        snapshotFlow {
            val visible = listState.layoutInfo.visibleItemsInfo
            val keys = visible.mapNotNull { it.key as? String }.filter { it.startsWith("message_") }
                .map { it.removePrefix("message_") }.toSet()
            Triple(
                keys,
                visible.maxOfOrNull { it.index } ?: -1,
                currentState.messages)
        }.distinctUntilChanged().collect { (keys, lastIndex, messages) ->
            onVisible(keys)
            if (messages.isNotEmpty() && lastIndex >= messages.size - 3 && currentState.hasOlderMessages) onLoadOlder()
        }
    }
    Scaffold(
        modifier = modifier.fillMaxSize().testTag("chat_screen").imePadding(),
        containerColor = colors.background,
        topBar = {
            Row(
                Modifier.fillMaxWidth().testTag("chat_header").statusBarsPadding().padding(12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                IconButton(onClick = onBack) {
                    Icon(
                        painterResource(R.drawable.back_icon),
                        stringResource(R.string.chat_back),
                        tint = colors.textPrimary
                    )
                }
                if (state.isLoading) {
                    SkeletonBlock(
                        Modifier.size(40.dp),
                        CircleShape
                    )
                    SkeletonBlock(Modifier.width(140.dp).height(18.dp))
                } else {
                    if (state.chat?.deletedAccount == null) ProfileAvatar(
                        avatarResId = R.drawable.no_pfp_icon,
                        imageUrl = state.participant?.profileImageUrl,
                        modifier = Modifier.size(40.dp),
                        isVerified = state.participant?.isEmailVerified == true,
                        isBirthday = state.participant?.isBirthdayToday == true
                    )
                    Text(
                        text = if (state.chat?.deletedAccount != null) stringResource(R.string.chat_deleted_user)
                        else state.participant?.username?.asUserHandle() ?: stringResource(R.string.chat_title),
                        modifier = state.participant?.takeIf { state.chat?.deletedAccount == null }?.let { participant ->
                            Modifier.clickable { onProfileClick(participant.id.toString()) }
                        } ?: Modifier,
                        style = MaterialTheme.typography.titleSmall,
                        color = colors.textPrimary
                    )
                }
            }
        },
        bottomBar = {
            if (state.chat?.deletedAccount == null) ChatComposer(
                state.inputText,
                state.selectedPhotoUri,
                state.isSending,
                onTextChange,
                onSelectPhoto,
                onRemovePhoto,
                onSend,
                Modifier.navigationBarsPadding()
            )
        }
    ) { padding ->
        // El encabezado y el compositor mantienen todo el ancho; solo se centra el cuerpo.
        Box(
            modifier = Modifier.padding(padding).fillMaxSize(),
            contentAlignment = Alignment.TopCenter
        ) {
            Column(
                Modifier.fillMaxHeight().fillMaxWidth(state.contentWidthFraction)
            ) {
                state.error?.let { error ->
                    Row(
                        Modifier.fillMaxWidth().padding(horizontal = 16.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            stringResource(error),
                            modifier = Modifier.weight(1f),
                            color = colors.error,
                            style = MaterialTheme.typography.bodySmall
                        )
                        TextButton(onClick = if (error == R.string.chat_history_error) onLoadOlder else onRetry) {
                            Text(
                                stringResource(R.string.home_feed_retry),
                                color = colors.primaryText
                            )
                        }
                    }
                }
                when {
                    state.isLoading -> ChatSkeleton(Modifier.weight(1f))

                    state.messages.isEmpty() -> Box(
                        Modifier.fillMaxSize(),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            stringResource(R.string.chat_empty_conversation),
                            color = colors.textSecondary
                        )
                    }

                    else -> LazyColumn(
                        state = listState,
                        reverseLayout = true,
                        modifier = Modifier.weight(1f).testTag("chat_messages"),
                        contentPadding = PaddingValues(
                            horizontal = 16.dp,
                            vertical = 12.dp
                        )
                    ) {
                        items(
                            state.messages,
                            key = { "message_${it.message.key}" }) { content ->
                            Column {
                                content.dayHeader?.let { ChatDayDivider(it) }
                                ChatMessageBubble(
                                    content,
                                    {
                                        onLike(
                                            content.message.key,
                                            true
                                        )
                                    },
                                    {
                                        onLike(
                                            content.message.key,
                                            false
                                        )
                                    },
                                    onReview,
                                    likeEnabled = state.chat?.deletedAccount == null && content.message.key !in state.pendingLikeKeys
                                )
                            }
                        }
                        if (state.hasOlderMessages || state.isLoadingOlder) item(key = "history") {
                            Box(
                                Modifier.fillMaxWidth().padding(12.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                if (state.isLoadingOlder) CircularProgressIndicator(color = colors.primaryText)
                                else TextButton(onClick = onLoadOlder) {
                                    Text(
                                        stringResource(R.string.chat_older),
                                        color = colors.primaryText
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

/** Previsualiza la conversación vacía sin abrir un listener ni un selector de imágenes. */
@Preview(showBackground = true)
@Composable
private fun ChatViewPreview() {
    DevicersAppTheme {
        ChatView(
            chatId = "",
            viewModel = null,
            onBack = {},
            onReview = {})
    }
}
