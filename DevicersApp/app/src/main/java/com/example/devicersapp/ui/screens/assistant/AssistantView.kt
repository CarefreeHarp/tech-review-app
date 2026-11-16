package com.example.devicersapp.ui.screens.assistant

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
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
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.example.devicersapp.R
import com.example.devicersapp.ui.screens.assistant.components.AssistantCenteredMessage
import com.example.devicersapp.ui.screens.assistant.components.AssistantMessageBubble
import com.example.devicersapp.ui.screens.assistant.components.AssistantPhotoOptions
import com.example.devicersapp.ui.screens.assistant.components.AssistantThinking
import com.example.devicersapp.ui.screens.chat.components.ChatComposer
import com.example.devicersapp.ui.theme.CardMetadataText
import com.example.devicersapp.ui.theme.DevicersAppTheme
import com.example.devicersapp.ui.theme.LocalDevicersColors

/**
 * Conecta el asistente con su ViewModel y con el selector de fotos y la cámara del sistema.
 * Solo registra esos dos lanzadores; el estado de la foto y del panel vive en el ViewModel.
 */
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
    // El ViewModel recuerda en qué archivo escribe la cámara y solo lo usa si la persona confirmó la foto.
    val camera = rememberLauncherForActivityResult(ActivityResultContracts.TakePicture()) { saved ->
        viewModel.onCameraResult(saved)
    }
    AssistantViewContent(
        state = state,
        onBack = onBack,
        onTextChange = viewModel::onTextChange,
        onSelectPhoto = viewModel::onSelectPhoto,
        onDismissPhotoOptions = viewModel::onDismissPhotoOptions,
        onTakePhoto = {
            viewModel.onTakePhoto()?.let { uri ->
                // Si el celular no tiene app de cámara, se avisa en lugar de cerrar la app.
                runCatching { camera.launch(Uri.parse(uri)) }.onFailure { viewModel.onCameraUnavailable() }
            }
        },
        onPickFromGallery = {
            viewModel.onDismissPhotoOptions()
            picker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
        },
        onRemovePhoto = { viewModel.onPhotoSelected(null) },
        onSend = viewModel::send,
        onRetryCatalog = viewModel::loadCatalog,
        onProductClick = onProductClick,
        onReviewClick = onReviewClick,
        modifier = modifier
    )
}

/**
 * Chat con el asistente: encabezado, mensajes con los productos recomendados y sus reseñas
 * destacadas, el mismo editor de los chats y el panel para elegir la foto.
 */
@Composable
fun AssistantViewContent(
    state: AssistantState,
    onBack: () -> Unit,
    onTextChange: (String) -> Unit,
    onSelectPhoto: () -> Unit,
    onDismissPhotoOptions: () -> Unit,
    onTakePhoto: () -> Unit,
    onPickFromGallery: () -> Unit,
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
    if (state.showPhotoOptions) AssistantPhotoOptions(
        onDismiss = onDismissPhotoOptions,
        onTakePhoto = onTakePhoto,
        onPickFromGallery = onPickFromGallery
    )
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
                Image(
                    painter = painterResource(
                        if (colors.isDarkTheme) R.drawable.logo_icono_oscuro else R.drawable.logo_icono_claro
                    ),
                    contentDescription = null,
                    modifier = Modifier.size(33.8.dp)
                )
                Text(
                    stringResource(R.string.assistant_title),
                    style = MaterialTheme.typography.titleMedium,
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
                !state.isAvailable -> AssistantCenteredMessage(stringResource(R.string.product_ai_summary_missing_api_key))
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
            onDismissPhotoOptions = {},
            onTakePhoto = {},
            onPickFromGallery = {},
            onRemovePhoto = {},
            onSend = {},
            onRetryCatalog = {},
            onProductClick = {},
            onReviewClick = {}
        )
    }
}
