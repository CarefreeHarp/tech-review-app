package com.example.devicersapp.ui.screens.chats

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import com.example.devicersapp.R
import com.example.devicersapp.ui.theme.DevicersAppTheme
import com.example.devicersapp.ui.theme.LocalDevicersColors
import com.example.devicersapp.ui.utils.chat.ChatListSkeleton
import com.example.devicersapp.ui.utils.chat.ChatListItem
import com.example.devicersapp.ui.screens.chats.components.ChatNotesRow
import com.example.devicersapp.ui.screens.chats.components.ChatsEmptyContent
import com.example.devicersapp.ui.screens.chats.components.NoteEditorDialog
import com.example.devicersapp.ui.utils.refresh.DevicersPullToRefresh
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll

/** Observa la lista y libera sus listeners; un ViewModel nulo permite previsualizar la raíz sin servicios. */
@Composable
fun ChatsView(
    viewModel: ChatsViewModel?,
    onChatClick: (String) -> Unit,
    onFindUsers: () -> Unit,
    modifier: Modifier = Modifier
) {
    val state = viewModel?.uiState?.collectAsState()?.value ?: ChatsState(isLoading = false)
    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) {
        viewModel?.onResume()
        viewModel?.loadNotes()
    }
    LifecycleEventEffect(Lifecycle.Event.ON_STOP) { viewModel?.onStop() }
    ChatsViewContent(
        state,
        onChatClick,
        onFindUsers,
        { viewModel?.onResume() },
        modifier,
        onOwnNoteClick = { viewModel?.openNoteEditor() },
        onNoteDraftChange = { viewModel?.onNoteDraftChange(it) },
        onPublishNote = { viewModel?.saveNote() },
        onDeleteNote = { viewModel?.deleteNote() },
        onDismissNoteEditor = { viewModel?.dismissNoteEditor() },
        onRefresh = { viewModel?.onRefresh() }
    )
}

/**
 * Compone carga, error, vacío o filas; el Scaffold y la barra inferior pertenecen a navegación.
 *
 * @param onRefresh Acción solicitada al deslizar hacia abajo sobre la lista para recargarla.
 */
@Composable
fun ChatsViewContent(
    state: ChatsState,
    onChatClick: (String) -> Unit,
    onFindUsers: () -> Unit,
    onRetry: () -> Unit,
    modifier: Modifier = Modifier,
    onOwnNoteClick: () -> Unit = {},
    onNoteDraftChange: (String) -> Unit = {},
    onPublishNote: () -> Unit = {},
    onDeleteNote: () -> Unit = {},
    onDismissNoteEditor: () -> Unit = {},
    onRefresh: () -> Unit = {}
) {
    val colors = LocalDevicersColors.current
    if (state.noteEditorOpen) {
        NoteEditorDialog(
            draft = state.noteDraft,
            hasNote = state.ownNote != null,
            saving = state.noteSaving,
            errorResId = state.noteError,
            onDraftChange = onNoteDraftChange,
            onPublish = onPublishNote,
            onDelete = onDeleteNote,
            onDismiss = onDismissNoteEditor
        )
    }
    Column(
        modifier.fillMaxSize().testTag("chats_screen").padding(horizontal = 20.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        Text(
            stringResource(R.string.chat_title),
            style = MaterialTheme.typography.headlineSmall,
            color = colors.textPrimary,
            modifier = Modifier.padding(top = 20.dp)
        )
        // Las notas de amigos mutuos van sobre la lista, también cuando aún no hay chats.
        if (!state.isLoading) {
            ChatNotesRow(
                ownNote = state.ownNote,
                ownProfileImageUrl = state.ownProfileImageUrl,
                friendNotes = state.friendNotes,
                onOwnNoteClick = onOwnNoteClick
            )
        }
        // El título y las notas quedan fijos; el gesto se detecta sobre la lista o su estado vacío.
        DevicersPullToRefresh(
            isRefreshing = state.isRefreshing,
            onRefresh = onRefresh,
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
        ) {
            when {
                state.isLoading -> ChatListSkeleton(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(bottom = 110.dp)
                )

                // Los estados sin lista se hacen desplazables para que también acepten el gesto.
                state.error != null -> Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState())) {
                    Text(
                        stringResource(state.error),
                        color = colors.error
                    )
                    TextButton(onClick = onRetry) {
                        Text(
                            stringResource(R.string.home_feed_retry),
                            color = colors.primaryText
                        )
                    }
                }

                state.chats.isEmpty() -> BoxWithConstraints(Modifier.fillMaxSize()) {
                    // La altura mínima conserva el centrado vertical aunque el contenido sea desplazable.
                    ChatsEmptyContent(
                        onFindUsers,
                        Modifier
                            .verticalScroll(rememberScrollState())
                            .heightIn(min = maxHeight)
                    )
                }

                else -> LazyColumn(
                    Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(bottom = 110.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    items(
                        state.chats,
                        key = { it.chat.id }) { chat ->
                        ChatListItem(
                            chat,
                            { onChatClick(chat.chat.id) })
                    }
                }
            }
        }
    }
}

/** Previsualiza la vista raíz vacía sin iniciar servicios ni construir repositorios. */
@Preview(showBackground = true)
@Composable
private fun ChatsViewPreview() {
    DevicersAppTheme {
        ChatsView(
            viewModel = null,
            onChatClick = {},
            onFindUsers = {})
    }
}
