package com.example.devicersapp.ui.screens.admin_products

import androidx.compose.ui.unit.Dp
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.devicersapp.R
import com.example.devicersapp.data.repository.ProductRepository
import com.example.devicersapp.data.repository.UserRepository
import com.example.devicersapp.ui.models.ProductInfo
import com.example.devicersapp.ui.utils.adaptive.AppWindowSize
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

/** Carga el catálogo completo para el administrador, lo filtra por texto y activa o desactiva productos. */
@HiltViewModel
class AdminProductsViewModel @Inject constructor(
    private val users: UserRepository,
    private val catalog: ProductRepository
) : ViewModel() {
    private val _uiState = MutableStateFlow(AdminProductsState())
    val uiState: StateFlow<AdminProductsState> = _uiState

    // Catálogo completo; el estado solo expone la parte que coincide con el buscador.
    private var allProducts: List<ProductInfo> = emptyList()

    /** Ajusta los márgenes como el resto de pantallas sin recargar el catálogo. */
    fun onWindowWidthChanged(windowWidth: Dp) {
        val windowSize = AppWindowSize.fromWidth(windowWidth)
        _uiState.update {
            it.copy(
                windowSize = windowSize,
                contentWidthFraction = when (windowSize) {
                    AppWindowSize.Compact -> 1f
                    AppWindowSize.Intermediate -> 0.8f
                    AppWindowSize.Large -> 0.6f
                }
            )
        }
    }

    /**
     * Consulta todos los productos, también los inactivos. La marca is_admin se vuelve a comprobar porque
     * la ruta existe para todos, aunque el acceso solo se muestre a los administradores.
     */
    fun loadProducts() {
        _uiState.update {
            it.copy(
                loading = true,
                errorMessageResId = null,
                actionErrorResId = null
            )
        }
        viewModelScope.launch {
            try {
                if (!users.getAuthenticatedUser().isAdmin) {
                    _uiState.update {
                        it.copy(
                            loading = false,
                            errorMessageResId = R.string.admin_not_authorized
                        )
                    }
                    return@launch
                }
                allProducts = catalog.getProducts(includeInactive = true).getOrThrow()
                    .sortedBy { it.name.lowercase() }
                _uiState.update {
                    it.copy(
                        loading = false,
                        products = filtered(it.query)
                    )
                }
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (error: Exception) {
                _uiState.update {
                    it.copy(
                        loading = false,
                        errorMessageResId = R.string.admin_products_load_error
                    )
                }
            }
        }
    }

    /** Guarda el texto del buscador y vuelve a filtrar el catálogo ya cargado. */
    fun onQueryChange(query: String) {
        _uiState.update {
            it.copy(
                query = query,
                products = filtered(query)
            )
        }
    }

    /** Desactiva un producto activo o reactiva uno inactivo, y actualiza la lista sin recargarla. */
    fun onToggleActive(productId: Int) {
        // Una sola acción a la vez evita cambios contradictorios con toques seguidos.
        if (_uiState.value.processingProductId != null) return
        val product = allProducts.firstOrNull { it.id == productId } ?: return
        _uiState.update {
            it.copy(
                processingProductId = productId,
                actionErrorResId = null
            )
        }
        viewModelScope.launch {
            val result = catalog.setProductActive(
                productId,
                !product.isActive
            )
            if (result.isSuccess) {
                allProducts = allProducts.map {
                    if (it.id == productId) it.copy(isActive = !product.isActive) else it
                }
            }
            _uiState.update { state ->
                state.copy(
                    processingProductId = null,
                    products = filtered(state.query),
                    actionErrorResId = if (result.isSuccess) null else R.string.admin_product_status_error
                )
            }
        }
    }

    /** Productos cuyo nombre o marca contienen el texto, sin distinguir mayúsculas; sin texto, todos. */
    private fun filtered(query: String): List<ProductInfo> {
        if (query.isBlank()) return allProducts
        val text = query.trim()
        return allProducts.filter {
            it.name.contains(text, ignoreCase = true) || it.brandName.contains(text, ignoreCase = true)
        }
    }
}
