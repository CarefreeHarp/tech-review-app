package com.example.devicersapp.ui.screens.product

import com.example.devicersapp.ui.utils.adaptive.AppWindowSize
import com.example.devicersapp.data.ai.ProductChatMessage
import com.example.devicersapp.data.ai.ReviewSummary
import com.example.devicersapp.ui.models.ArticleStoreInfo
import com.example.devicersapp.ui.models.ProductInfo
import com.example.devicersapp.ui.models.ReviewInfo

/** Representa el estado visible de la pantalla de detalle de producto. */
data class ProductState(
    val windowSize: AppWindowSize = AppWindowSize.Compact,
    val contentWidthFraction: Float = 1f,
    val ratingWidthFraction: Float = 1f,
    // La disponibilidad solo indica que se configuró una clave, no que sea válida.
    val isSummaryAvailable: Boolean = false,
    val isSummaryLoading: Boolean = false,
    val reviewSummary: ReviewSummary? = null,
    val summaryFailed: Boolean = false,
    // Chat con IA sobre las reseñas del producto.
    val isChatAvailable: Boolean = false,
    val isChatOpen: Boolean = false,
    val chatMessages: List<ProductChatMessage> = emptyList(),
    val chatDraft: String = "",
    val isChatLoading: Boolean = false,
    @param:androidx.annotation.StringRes val chatErrorResId: Int? = null,
    // Tiendas del producto con sus enlaces; el chat las muestra cuando la persona quiere comprarlo.
    val stores: List<ArticleStoreInfo> = emptyList(),
    val product: ProductInfo? = null,
    val reviews: List<ReviewInfo> = emptyList(),
    val isLoading: Boolean = false,
    val isCheckingReview: Boolean = false,
    @param:androidx.annotation.StringRes val reviewCheckErrorResId: Int? = null,
    val errorMessage: String? = null,
    @param:androidx.annotation.StringRes val errorMessageResId: Int? = null,
    val globalRatingCount: Int = 0, /** Total de calificaciones activas, sin filtrar por privacidad. */
    val globalAverageRating: Double = 0.0, /** Promedio calculado con todas las calificaciones activas. */
    val globalRatingDistribution: Map<Int, Int> = emptyMap() /** Cantidad de calificaciones por estrella. Claves entre 1 y 5.*/
)
