package com.example.devicersapp.ui.screens.assistant.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import coil3.compose.AsyncImage
import com.example.devicersapp.R
import com.example.devicersapp.data.ai.AssistantMessage
import com.example.devicersapp.ui.models.ProductInfo
import com.example.devicersapp.ui.screens.found_products.components.FoundProductCard
import com.example.devicersapp.ui.theme.CardMetadataText
import com.example.devicersapp.ui.theme.DevicersAppTheme
import com.example.devicersapp.ui.theme.LocalDevicersColors

/** Botón flotante redondo que abre el asistente de productos con IA. */
@Composable
fun AssistantButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = LocalDevicersColors.current
    FloatingActionButton(
        onClick = onClick,
        modifier = modifier.testTag("assistant_button"),
        containerColor = colors.primary,
        contentColor = colors.textOnPrimary,
        shape = CircleShape
    ) {
        Icon(
            painter = painterResource(R.drawable.assistant_icon),
            contentDescription = stringResource(R.string.assistant_open),
            modifier = Modifier.size(26.dp)
        )
    }
}

/**
 * Mensaje del asistente o de la persona. Las respuestas muestran las tarjetas de los productos
 * recomendados.
 */
@Composable
fun AssistantMessageBubble(
    message: AssistantMessage,
    products: Map<Int, ProductInfo>,
    onProductClick: (Int) -> Unit
) {
    val colors = LocalDevicersColors.current
    Column(
        modifier = Modifier.fillMaxWidth(),
        horizontalAlignment = if (message.fromUser) Alignment.End else Alignment.Start
    ) {
        message.imageUri?.let { uri ->
            AsyncImage(
                model = uri,
                contentDescription = stringResource(R.string.chat_photo),
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .size(180.dp)
                    .clip(RoundedCornerShape(14.dp))
            )
            if (message.text.isNotBlank()) Spacer(modifier = Modifier.height(4.dp))
        }
        if (message.text.isNotBlank()) Text(
            text = message.text,
            modifier = Modifier
                .widthIn(max = 300.dp)
                .background(
                    color = if (message.fromUser) colors.primary else colors.surface,
                    shape = RoundedCornerShape(14.dp)
                )
                .padding(horizontal = 12.dp, vertical = 8.dp),
            color = if (message.fromUser) colors.textOnPrimary else colors.textPrimary,
            style = MaterialTheme.typography.bodyMedium
        )

        message.productIds.mapNotNull { products[it] }.forEach { product ->
            Spacer(modifier = Modifier.height(10.dp))
            FoundProductCard(
                product = product,
                modifier = Modifier.testTag("assistant_product_${product.id}"),
                onClick = { onProductClick(product.id) }
            )

        }
    }
}

/** Texto pequeño que se muestra mientras Gemini responde. */
@Composable
fun AssistantThinking() {
    Text(
        text = stringResource(R.string.assistant_thinking),
        modifier = Modifier.testTag("assistant_loading"),
        color = LocalDevicersColors.current.textSecondary,
        style = CardMetadataText
    )
}

/** Vista previa de una pregunta y una respuesta sin productos. */
@Composable
@Preview(showBackground = true)
fun AssistantMessageBubblePreview() {
    DevicersAppTheme {
        Column {
            AssistantMessageBubble(
                message = AssistantMessage(fromUser = true, text = "¿Qué celular tiene buena cámara?"),
                products = emptyMap(),
                onProductClick = {}
            )
            AssistantMessageBubble(
                message = AssistantMessage(fromUser = false, text = "Te recomiendo estos dos, los mejor valorados en fotos."),
                products = emptyMap(),
                onProductClick = {}
            )
        }
    }
}
