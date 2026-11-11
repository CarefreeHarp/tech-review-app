package com.example.devicersapp.ui.screens.found_products

import com.example.devicersapp.ui.models.ProductInfo
import com.example.devicersapp.ui.utils.adaptive.AppWindowSize

/**
 * Representa el estado visible de la pantalla de productos encontrados.
 */
data class FoundProductsState(
    val windowSize: AppWindowSize = AppWindowSize.Compact,
    val contentWidthFraction: Float = 1f,
    val results: List<ProductInfo> = emptyList(),
    val searchText: String = "",
    val isLoading: Boolean = false,
    @param:androidx.annotation.StringRes val errorMessage: Int? = null
)
