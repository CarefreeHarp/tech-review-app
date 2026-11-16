package com.example.devicersapp.ui.screens.assistant

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.example.devicersapp.R
import com.example.devicersapp.ui.screens.assistant.components.AssistantMessageBubble
import com.example.devicersapp.ui.screens.assistant.components.AssistantPhotoOptions
import com.example.devicersapp.ui.screens.assistant.components.AssistantSuggestions
import com.example.devicersapp.ui.screens.assistant.components.AssistantThinking
import com.example.devicersapp.ui.screens.chat.components.ChatComposer
import com.example.devicersapp.ui.theme.CardMetadataText
import com.example.devicersapp.ui.theme.DevicersAppTheme
import com.example.devicersapp.ui.theme.LocalDevicersColors

/** Conecta el asistente con su ViewModel y con el selector de fotos del sistema. */
@Composable
fun AssistantView(
    viewModel: AssistantViewModel,
    onBack: () -> Unit,
    onProductClick: (Int) -> Unit,
    onReviewClick: (Int) -> Unit,
    modifier: Modifier = Modifier
) {
    val state by viewModel.uiState.collectAsState()
    val picker = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) {
        viewModel.onPhotoSelected(it?.toString())
    }
    // La cámara guarda la foto en el archivo preparado; solo se usa si la persona la confirmó.
    var cameraPhotoUri by rememberSaveable { mutableStateOf<String?>(null) }
    val camera = rememberLauncherForActivityResult(ActivityResultContracts.TakePicture()) { saved ->
        if (saved) viewModel.onPhotoSelected(cameraPhotoUri)
    }
    var showPhotoOptions by rememberSaveable { mutableStateOf(false) }
    if (showPhotoOptions) AssistantPhotoOptions(
        onDismiss = { showPhotoOptions = false },
        onTakePhoto = {
            showPhotoOptions = false
            viewModel.createCameraPhotoUri()?.let { uri ->
                cameraPhotoUri = uri
                // Si el celular no tiene app de cámara, no se abre nada en lugar de cerrar la app.
                runCatching { camera.launch(Uri.parse(uri)) }
            }
        },
        onPickFromGallery = {
            showPhotoOptions = false
            picker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
        }
    )
    AssistantViewContent(
        state = state,
        onBack = onBack,
        onTextChange = viewModel::onTextChange,
        onSelectPhoto = { showPhotoOptions = true },
        onRemovePhoto = { viewModel.onPhotoSelected(null) },
        onSend = viewModel::send,
        onRetryCatalog = viewModel::loadCatalog,
        onProductClick = onProductClick,
        onReviewClick = onReviewClick,
        modifier = modifier
    )
}

/**
 * Chat con el asistente: encabezado, mensajes con los productos recomendados y el mismo editor de
 * los chats, que ya permite adjuntar una foto.
 */
@Composable
fun AssistantViewContent(
    state: AssistantState,
    onBack: () -> Unit,
    onTextChange: (String) -> Unit,
    onSelectPhoto: () -> Unit,
    onRemovePhoto: () -> Unit,
    onSend: (String?) -> Unit,
    onRetryCatalog: () -> Unit,
    onProductClick: (Int) -> Unit,
    onReviewClick: (Int) -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = LocalDevicersColors.current
    val listState = rememberLazyListState()
    // Cada mensaje nuevo o la espera de la respuesta lleva la conversación al final.
    LaunchedEffect(state.messages.size, state.isSending) {
        val last = listState.layoutInfo.totalItemsCount - 1
        if (last >= 0) listState.animateScrollToItem(last)
    }
    Scaffold(
        modifier = modifier.fillMaxSize().testTag("assistant_screen").imePadding(),
        containerColor = colors.background,
        topBar = {
            Row(
                Modifier.fillMaxWidth().statusBarsPadding().padding(12.dp),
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
                Icon(
                    painterResource(R.drawable.assistant_icon),
                    contentDescription = null,
                    tint = colors.primaryText,
                    modifier = Modifier.size(26.dp)
                )
                Text(
                    stringResource(R.string.assistant_title),
                    style = MaterialTheme.typography.titleSmall,
                    color = colors.textPrimary
                )
            }
        },
        bottomBar = {
            if (state.isAvailable && state.catalogErrorResId == null) ChatComposer(
                state.inputText,
                state.selectedPhotoUri,
                state.isSending || state.isCatalogLoading,
                onTextChange,
                onSelectPhoto,
                onRemovePhoto,
                { onSend(null) },
                Modifier.navigationBarsPadding()
            )
        }
    ) { padding ->
        Box(Modifier.padding(padding).fillMaxSize()) {
            when {
                !state.isAvailable -> CenteredMessage(stringResource(R.string.product_ai_summary_missing_api_key))
                state.isCatalogLoading -> CircularProgressIndicator(
                    modifier = Modifier.align(Alignment.Center),
                    color = colors.primaryText
                )
                state.catalogErrorResId != null -> Box(Modifier.align(Alignment.Center)) {
                    TextButton(onClick = onRetryCatalog) {
                        Text(stringResource(state.catalogErrorResId), color = colors.primaryText)
                    }
                }
                else -> LazyColumn(
                    state = listState,
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    item {
                        AssistantMessageBubble(
                            message = com.example.devicersapp.data.ai.AssistantMessage(
                                fromUser = false,
                                text = stringResource(R.string.assistant_welcome)
                            ),
                            products = emptyMap(),
                            featuredReviews = emptyMap(),
                            onProductClick = onProductClick,
                            onReviewClick = onReviewClick
                        )
                        if (state.messages.isEmpty()) {
                            Spacer(Modifier.height(10.dp))
                            AssistantSuggestions(enabled = !state.isSending, onClick = onSend)
                        }
                    }
                    itemsIndexed(state.messages) { _, message ->
                        AssistantMessageBubble(
                            message = message,
                            products = state.products,
                            featuredReviews = state.featuredReviews,
                            onProductClick = onProductClick,
                            onReviewClick = onReviewClick
                        )
                    }
                    if (state.isSending) item { AssistantThinking() }
                    state.errorResId?.let { error ->
                        item {
                            Text(
                                stringResource(error),
                                modifier = Modifier.testTag("assistant_error"),
                                color = colors.error,
                                style = MaterialTheme.typography.bodySmall
                            )
                        }
                    }
                    item {
                        Text(
                            stringResource(R.string.product_ai_summary_disclaimer),
                            color = colors.textSecondary,
                            style = CardMetadataText
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun CenteredMessage(text: String) {
    Box(Modifier.fillMaxSize().padding(32.dp), contentAlignment = Alignment.Center) {
        Text(text, color = LocalDevicersColors.current.textSecondary, style = MaterialTheme.typography.bodyMedium)
    }
}

/** Vista previa del asistente con la conversación vacía. */
@Composable
@Preview(showBackground = true)
fun AssistantViewContentPreview() {
    DevicersAppTheme {
        AssistantViewContent(
            state = AssistantState(isAvailable = true, isCatalogLoading = false),
            onBack = {},
            onTextChange = {},
            onSelectPhoto = {},
            onRemovePhoto = {},
            onSend = {},
            onRetryCatalog = {},
            onProductClick = {},
            onReviewClick = {}
        )
    }
}
