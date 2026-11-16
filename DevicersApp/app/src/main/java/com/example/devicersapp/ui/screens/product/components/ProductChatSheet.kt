package com.example.devicersapp.ui.screens.product.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AssistChip
import androidx.compose.material3.AssistChipDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.example.devicersapp.R
import com.example.devicersapp.data.ai.ProductChatMessage
import com.example.devicersapp.ui.models.ArticleStoreInfo
import com.example.devicersapp.ui.models.ReviewInfo
import com.example.devicersapp.ui.screens.product.ProductState
import com.example.devicersapp.ui.theme.CardMetadataText
import com.example.devicersapp.ui.theme.DevicersAppTheme
import com.example.devicersapp.ui.theme.LocalDevicersColors

/** Botón flotante que abre el chat con IA sobre las reseñas del producto. */
@Composable
fun ProductChatButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = LocalDevicersColors.current
    FloatingActionButton(
        onClick = onClick,
        modifier = modifier.testTag("product_ai_chat_button"),
        containerColor = colors.primary,
        contentColor = colors.textOnPrimary,
        shape = CircleShape
    ) {
        Icon(
            painter = painterResource(R.drawable.product_chat_icon),
            contentDescription = stringResource(R.string.product_chat_open),
            modifier = Modifier.size(26.dp)
        )
    }
}

/**
 * Panel inferior con el chat que responde preguntas sobre el producto a partir de sus reseñas.
 * Cada respuesta muestra las reseñas en las que se basó y, si la persona quiere comprarlo, las
 * tiendas registradas. Como [com.example.devicersapp.ui.utils.chat.ReviewShareSheet], el estado
 * pertenece al ViewModel y el SheetState solo controla la presentación.
 *
 * @param onQuestionChange Actualiza la pregunta que se está escribiendo.
 * @param onSend Envía la pregunta escrita, o la sugerida si se recibe una.
 * @param onReviewClick Abre una reseña citada.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ProductChatSheet(
    state: ProductState,
    onDismiss: () -> Unit,
    onQuestionChange: (String) -> Unit,
    onSend: (String?) -> Unit,
    onReviewClick: (Int) -> Unit,
    modifier: Modifier = Modifier
) {
    if (!state.isChatOpen) return
    val colors = LocalDevicersColors.current
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        modifier = modifier,
        containerColor = colors.surface,
        contentColor = colors.textPrimary,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    ) {
        ProductChatContent(
            state = state,
            onQuestionChange = onQuestionChange,
            onSend = onSend,
            onReviewClick = onReviewClick
        )
    }
}

/** Contenido del chat: encabezado, mensajes, preguntas sugeridas y campo para escribir. */
@Composable
private fun ProductChatContent(
    state: ProductState,
    onQuestionChange: (String) -> Unit,
    onSend: (String?) -> Unit,
    onReviewClick: (Int) -> Unit
) {
    val colors = LocalDevicersColors.current
    val scrollState = rememberScrollState()
    // Cada mensaje nuevo o la espera de la respuesta lleva la conversación al final.
    LaunchedEffect(state.chatMessages.size, state.isChatLoading) {
        scrollState.animateScrollTo(scrollState.maxValue)
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("product_ai_chat")
            .padding(horizontal = 20.dp)
            .padding(bottom = 20.dp)
            .imePadding()
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(
                painter = painterResource(R.drawable.product_chat_icon),
                contentDescription = null,
                tint = colors.primaryText,
                modifier = Modifier.size(24.dp)
            )
            Spacer(modifier = Modifier.size(8.dp))
            Text(
                text = stringResource(R.string.product_chat_title),
                style = MaterialTheme.typography.titleLarge
            )
        }
        Spacer(modifier = Modifier.height(4.dp))
        Text(
            text = state.product?.let { stringResource(R.string.product_chat_subtitle_product, it.name) }
                ?: stringResource(R.string.product_chat_subtitle),
            color = colors.textSecondary,
            style = MaterialTheme.typography.bodySmall
        )

        if (!state.isChatAvailable) {
            Spacer(modifier = Modifier.height(12.dp))
            Text(
                text = stringResource(R.string.product_ai_summary_missing_api_key),
                color = colors.textSecondary,
                style = MaterialTheme.typography.bodySmall
            )
            return@Column
        }

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(max = 420.dp)
                .verticalScroll(scrollState)
        ) {
            if (state.chatMessages.isEmpty()) {
                Spacer(modifier = Modifier.height(12.dp))
                Text(
                    text = stringResource(R.string.product_chat_welcome),
                    modifier = Modifier
                        .widthIn(max = 300.dp)
                        .background(colors.surfaceSecondary, RoundedCornerShape(14.dp))
                        .padding(horizontal = 12.dp, vertical = 8.dp),
                    color = colors.textPrimary,
                    style = MaterialTheme.typography.bodyMedium
                )
                Spacer(modifier = Modifier.height(10.dp))
                SuggestedQuestions(
                    enabled = !state.isChatLoading,
                    onClick = onSend
                )
            }
            state.chatMessages.forEach { message ->
                Spacer(modifier = Modifier.height(10.dp))
                ChatBubble(
                    message = message,
                    reviews = state.reviews,
                    stores = state.stores,
                    onReviewClick = onReviewClick
                )
            }
            if (state.isChatLoading) {
                Spacer(modifier = Modifier.height(10.dp))
                Text(
                    text = stringResource(R.string.product_chat_thinking),
                    modifier = Modifier.testTag("product_ai_chat_loading"),
                    color = colors.textSecondary,
                    style = MaterialTheme.typography.bodySmall
                )
            }
        }

        state.chatErrorResId?.let { error ->
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = stringResource(error),
                modifier = Modifier.testTag("product_ai_chat_error"),
                color = colors.error,
                style = MaterialTheme.typography.bodySmall
            )
        }

        Spacer(modifier = Modifier.height(12.dp))
        Row(verticalAlignment = Alignment.CenterVertically) {
            OutlinedTextField(
                value = state.chatDraft,
                onValueChange = onQuestionChange,
                enabled = !state.isChatLoading,
                placeholder = { Text(stringResource(R.string.product_chat_hint)) },
                maxLines = 3,
                modifier = Modifier
                    .weight(1f)
                    .testTag("product_ai_chat_input"),
                textStyle = MaterialTheme.typography.bodyMedium,
                colors = OutlinedTextFieldDefaults.colors(
                    focusedTextColor = colors.textPrimary,
                    unfocusedTextColor = colors.textPrimary,
                    focusedBorderColor = colors.primaryText,
                    unfocusedBorderColor = colors.border,
                    cursorColor = colors.primaryText,
                    focusedPlaceholderColor = colors.textSecondary,
                    unfocusedPlaceholderColor = colors.textSecondary
                )
            )
            IconButton(
                onClick = { onSend(null) },
                enabled = !state.isChatLoading && state.chatDraft.isNotBlank(),
                modifier = Modifier.testTag("product_ai_chat_send")
            ) {
                if (state.isChatLoading) CircularProgressIndicator(
                    modifier = Modifier.size(22.dp),
                    color = colors.primaryText,
                    strokeWidth = 2.dp
                )
                else Icon(
                    painter = painterResource(R.drawable.send_icon),
                    contentDescription = stringResource(R.string.product_chat_send),
                    tint = colors.primaryText,
                    modifier = Modifier.size(24.dp)
                )
            }
        }

        Spacer(modifier = Modifier.height(8.dp))
        Text(
            text = stringResource(R.string.product_ai_summary_disclaimer),
            color = colors.textSecondary,
            style = CardMetadataText
        )
    }
}

/** Preguntas listas para tocar cuando el chat está vacío. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun SuggestedQuestions(
    enabled: Boolean,
    onClick: (String) -> Unit
) {
    val colors = LocalDevicersColors.current
    val suggestions = listOf(
        stringResource(R.string.product_chat_suggestion_worth),
        stringResource(R.string.product_chat_suggestion_problems),
        stringResource(R.string.product_chat_suggestion_buy)
    )
    FlowRow(
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        suggestions.forEach { suggestion ->
            AssistChip(
                onClick = { onClick(suggestion) },
                enabled = enabled,
                label = {
                    Text(
                        text = suggestion,
                        style = MaterialTheme.typography.bodySmall
                    )
                },
                colors = AssistChipDefaults.assistChipColors(labelColor = colors.primaryText)
            )
        }
    }
}

/** Burbuja de un mensaje; las respuestas de la IA incluyen sus reseñas citadas y las tiendas. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ChatBubble(
    message: ProductChatMessage,
    reviews: List<ReviewInfo>,
    stores: List<ArticleStoreInfo>,
    onReviewClick: (Int) -> Unit
) {
    val colors = LocalDevicersColors.current
    val uriHandler = LocalUriHandler.current
    Column(
        modifier = Modifier.fillMaxWidth(),
        horizontalAlignment = if (message.fromUser) Alignment.End else Alignment.Start
    ) {
        Text(
            text = message.text,
            modifier = Modifier
                .widthIn(max = 300.dp)
                .background(
                    color = if (message.fromUser) colors.primary else colors.surfaceSecondary,
                    shape = RoundedCornerShape(14.dp)
                )
                .padding(horizontal = 12.dp, vertical = 8.dp),
            color = if (message.fromUser) colors.textOnPrimary else colors.textPrimary,
            style = MaterialTheme.typography.bodyMedium
        )
        if (message.fromUser) return@Column

        val cited = message.citedReviewIds.mapNotNull { id -> reviews.firstOrNull { it.id == id } }
        if (cited.isNotEmpty()) {
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = stringResource(R.string.product_chat_based_on),
                color = colors.textSecondary,
                style = CardMetadataText
            )
            FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                cited.forEach { review ->
                    AssistChip(
                        onClick = { onReviewClick(review.id) },
                        label = {
                            Text(
                                text = stringResource(
                                    R.string.product_chat_citation,
                                    review.user?.username.orEmpty(),
                                    review.rating
                                ),
                                style = MaterialTheme.typography.bodySmall
                            )
                        },
                        colors = AssistChipDefaults.assistChipColors(labelColor = colors.primaryText)
                    )
                }
            }
        }

        if (message.showStores && stores.isNotEmpty()) {
            Spacer(modifier = Modifier.height(6.dp))
            FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                stores.forEach { store ->
                    // El enlace sale de Firestore, nunca del texto generado por la IA.
                    val url = store.productUrl ?: store.websiteUrl ?: return@forEach
                    AssistChip(
                        onClick = { runCatching { uriHandler.openUri(url) } },
                        label = {
                            Text(
                                text = stringResource(
                                    R.string.product_chat_store,
                                    store.name ?: stringResource(R.string.product_chat_store_unknown)
                                ),
                                style = MaterialTheme.typography.bodySmall
                            )
                        },
                        modifier = Modifier.testTag("product_ai_chat_store_${store.storeId}"),
                        colors = AssistChipDefaults.assistChipColors(labelColor = colors.primaryText)
                    )
                }
            }
        }
    }
}

/** Vista previa del contenido con una pregunta y una respuesta que muestra las tiendas. */
@Composable
@Preview(showBackground = true)
fun ProductChatContentPreview() {
    DevicersAppTheme {
        ProductChatContent(
            state = ProductState(
                isChatAvailable = true,
                chatMessages = listOf(
                    ProductChatMessage(fromUser = true, text = "¿Dónde lo compro?"),
                    ProductChatMessage(
                        fromUser = false,
                        text = "Abajo tienes las tiendas donde está disponible.",
                        showStores = true
                    )
                ),
                stores = listOf(
                    ArticleStoreInfo(1, "Alkosto", null, "https://www.alkosto.com"),
                    ArticleStoreInfo(2, "Falabella", null, "https://www.falabella.com.co")
                )
            ),
            onQuestionChange = {},
            onSend = {},
            onReviewClick = {}
        )
    }
}
