package com.example.devicersapp.ui.screens.assistant

import androidx.annotation.StringRes
import com.example.devicersapp.data.ai.AssistantMessage
import com.example.devicersapp.ui.models.ProductInfo
import com.example.devicersapp.ui.models.ReviewInfo

/** Estado visible del asistente de productos con IA. */
data class AssistantState(
    // La disponibilidad solo indica que se configuró una clave, no que sea válida.
    val isAvailable: Boolean = false,
    val isCatalogLoading: Boolean = true,
    @param:StringRes val catalogErrorResId: Int? = null,
    val messages: List<AssistantMessage> = emptyList(),
    // Productos del catálogo por ID, para dibujar las tarjetas que recomienda la IA.
    val products: Map<Int, ProductInfo> = emptyMap(),
    // Reseña mejor valorada de cada producto recomendado, con su autor.
    val featuredReviews: Map<Int, ReviewInfo> = emptyMap(),
    val inputText: String = "",
    val selectedPhotoUri: String? = null,
    // Panel inferior para elegir entre la cámara y la galería.
    val showPhotoOptions: Boolean = false,
    val isSending: Boolean = false,
    @param:StringRes val errorResId: Int? = null
)
