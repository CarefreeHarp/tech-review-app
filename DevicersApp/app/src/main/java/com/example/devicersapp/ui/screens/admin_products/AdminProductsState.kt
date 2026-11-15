package com.example.devicersapp.ui.screens.admin_products

import androidx.annotation.StringRes
import com.example.devicersapp.ui.models.ProductInfo
import com.example.devicersapp.ui.utils.adaptive.AppWindowSize

/**
 * Estado completo del catálogo del administrador, que incluye los productos inactivos.
 *
 * @param query Texto escrito en el buscador.
 * @param products Productos que coinciden con [query], ordenados por nombre.
 * @param processingProductId Producto cuyo estado se está cambiando; bloquea una segunda acción.
 * @param errorMessageResId Error que impide mostrar el catálogo, como no ser administrador.
 * @param actionErrorResId Error de una acción sobre un producto; la lista sigue visible.
 */
data class AdminProductsState(
    val windowSize: AppWindowSize = AppWindowSize.Compact,
    val contentWidthFraction: Float = 1f,
    val loading: Boolean = true,
    val query: String = "",
    val products: List<ProductInfo> = emptyList(),
    val processingProductId: Int? = null,
    @param:StringRes val errorMessageResId: Int? = null,
    @param:StringRes val actionErrorResId: Int? = null
)
