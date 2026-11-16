package com.example.devicersapp.ui.screens.create_review

import com.example.devicersapp.ui.utils.adaptive.AppWindowSize
import com.example.devicersapp.ui.models.ProductInfo
import com.example.devicersapp.ui.models.ProductCategoryContent

/**
 * Representa el estado visible de la pantalla para crear una reseña.
 */
data class CreateReviewState(
    val windowSize: AppWindowSize = AppWindowSize.Compact,
    val contentWidthFraction: Float = 1f,
    val categories: List<ProductCategoryContent> = emptyList(),
    val products: List<ProductInfo> = emptyList(),
    val filteredProducts: List<ProductInfo> = emptyList(),
    val searchText: String = "",
    val selectedCategoryId: String = "all",
    val isLoading: Boolean = false,
    // Recarga pedida al deslizar: el catálogo actual sigue visible hasta que llega el nuevo.
    val isRefreshing: Boolean = false,
    val isLoadingMore: Boolean = false,
    val hasMoreProducts: Boolean = false,
    @param:androidx.annotation.StringRes val loadMoreError: Int? = null,
    val checkingProductId: Int? = null,
    val reviewCheckErrorProductId: Int? = null,
    @param:androidx.annotation.StringRes val reviewCheckErrorResId: Int? = null,
    @param:androidx.annotation.StringRes val errorMessage: Int? = null
)
