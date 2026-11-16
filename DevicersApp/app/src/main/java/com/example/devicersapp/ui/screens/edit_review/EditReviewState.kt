package com.example.devicersapp.ui.screens.edit_review

import com.example.devicersapp.ui.utils.adaptive.AppWindowSize
import androidx.annotation.StringRes
import com.example.devicersapp.data.ai.ReviewText
import com.example.devicersapp.ui.models.ProductContent

/** Estado completo del formulario que modifica una reseña existente. */
data class EditReviewState(
    val windowSize: AppWindowSize = AppWindowSize.Compact,
    val contentWidthFraction: Float = 1f,
    val reviewId: Int? = null,
    val product: ProductContent? = null,
    val rating: Int = -1,
    val title: String = "",
    val experience: String = "",
    val advantage: String = "",
    val disadvantage: String = "",
    val loading: Boolean = false,
    val saving: Boolean = false,
    val saved: Boolean = false,
    val canEdit: Boolean = false,
    // Mejora de redacción con IA: si está en curso y el texto previo para poder deshacerla.
    val improving: Boolean = false,
    val textBeforeImprovement: ReviewText? = null,
    @param:StringRes val errorResId: Int? = null
)
