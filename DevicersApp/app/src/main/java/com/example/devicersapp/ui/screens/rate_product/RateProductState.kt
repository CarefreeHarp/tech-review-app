package com.example.devicersapp.ui.screens.rate_product

import com.example.devicersapp.ui.utils.adaptive.AppWindowSize
import com.example.devicersapp.data.ai.ReviewText
import com.example.devicersapp.ui.models.ProductContent

/** Representa el producto calificado y el formulario completo de la reseña. */
data class RateProductState(
    val windowSize: AppWindowSize = AppWindowSize.Compact,
    val contentWidthFraction: Float = 1f,
    val product: ProductContent? = null,
    val rating: Int = -1,
    val title: String = "",
    val experience: String = "",
    val advantage: String = "",
    val disadvantage: String = "",
    val shareLocation: Boolean = false,
    val loading: Boolean = false,
    val saving: Boolean = false,
    val published: Boolean = false,
    // Mejora de redacción con IA: si está en curso y el texto previo para poder deshacerla.
    val improving: Boolean = false,
    val textBeforeImprovement: ReviewText? = null,
    @param:androidx.annotation.StringRes val error: Int? = null
)
