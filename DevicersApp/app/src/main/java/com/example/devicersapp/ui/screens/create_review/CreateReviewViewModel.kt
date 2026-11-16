package com.example.devicersapp.ui.screens.create_review

import androidx.compose.ui.unit.Dp
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.devicersapp.ui.models.ProductInfo
import com.example.devicersapp.R
import com.example.devicersapp.ui.models.ProductCategoryContent
import com.example.devicersapp.data.repository.ProductRepository
import com.example.devicersapp.data.repository.CategoryRepository
import com.example.devicersapp.data.repository.ReviewRepository
import com.example.devicersapp.data.repository.UserRepository
import com.example.devicersapp.data.utils.Utils
import com.example.devicersapp.ui.utils.adaptive.AppWindowSize
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.net.ConnectException
import java.net.SocketTimeoutException
import javax.inject.Inject

/**
 * Conserva el estado y la lógica de búsqueda para crear una reseña.
 */
@HiltViewModel
class CreateReviewViewModel @Inject constructor(
    private val productRepository: ProductRepository,
    private val categoryRepository: CategoryRepository,
    private val reviewRepository: ReviewRepository,
    private val users: UserRepository
) : ViewModel() {

    private val _uiState =
        MutableStateFlow(CreateReviewState())

    val uiState: StateFlow<CreateReviewState> =
        _uiState

    /** Recolección activa del catálogo en vivo; se reemplaza al reintentar la carga. */
    private var productsJob: Job? = null
    private var productCursor: Int? = null
    private var hasMoreSourceProducts = true
    private var visibleProductLimit = 10

    init {
        loadProducts()
        observeRecentProducts()
    }

    /** Vigila la primera página sin mantener una escucha del catálogo completo. */
    private fun observeRecentProducts() {
        viewModelScope.launch {
            var previous: List<ProductInfo>? = null
            try {
                productRepository.listenRecentProducts().collect { recent ->
                    if (previous != null && previous != recent) loadProducts()
                    previous = recent
                }
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (_: Exception) {
                // La lectura paginada mantiene su propio manejo de errores y reintento.
            }
        }
    }

    /** Ajusta el ancho del catálogo sin recargar productos ni perder los filtros elegidos. */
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

    /** Consulta la fuente activa antes de abrir el formulario del producto seleccionado. */
    fun onProductSelected(
        product: ProductInfo,
        onAllowed: (ProductInfo) -> Unit
    ) {
        if (_uiState.value.checkingProductId != null) return
        _uiState.update {
            it.copy(
                checkingProductId = product.id,
                reviewCheckErrorProductId = null,
                reviewCheckErrorResId = null
            )
        }
        viewModelScope.launch {
            try {
                val uid = Utils.getCurrentUserId()
                check(uid.isNotBlank())
                val userId = users.getAuthenticatedUser().id
                val exists = reviewRepository.hasUserReviewForProduct(
                    userId = userId,
                    productId = product.id
                ).getOrThrow()
                check(Utils.getCurrentUserId() == uid)
                _uiState.update {
                    it.copy(
                        checkingProductId = null,
                        reviewCheckErrorProductId = product.id.takeIf { exists },
                        reviewCheckErrorResId = R.string.review_already_exists.takeIf { exists }
                    )
                }
                if (!exists) onAllowed(product)
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (error: Exception) {
                _uiState.update {
                    it.copy(
                        checkingProductId = null,
                        reviewCheckErrorProductId = product.id,
                        reviewCheckErrorResId = R.string.review_check_error
                    )
                }
            }
        }
    }

    /** Carga las categorías y la primera página del catálogo. */
    fun loadProducts() = load(refreshing = false)

    /** Recarga categorías y catálogo al deslizar hacia abajo, sin vaciar la lista mientras llegan. */
    fun onRefresh() {
        val current = _uiState.value
        if (current.isLoading || current.isRefreshing) return
        load(refreshing = true)
    }

    private fun load(refreshing: Boolean) {
        productsJob?.cancel()
        productCursor = null
        hasMoreSourceProducts = true
        visibleProductLimit = 10
        _uiState.update {
            if (refreshing) {
                it.copy(
                    isRefreshing = true,
                    isLoadingMore = false,
                    errorMessage = null,
                    loadMoreError = null
                )
            } else {
                it.copy(
                    products = emptyList(),
                    filteredProducts = emptyList(),
                    isLoading = true,
                    isRefreshing = false,
                    isLoadingMore = false,
                    hasMoreProducts = false,
                    errorMessage = null,
                    loadMoreError = null
                )
            }
        }
        productsJob = viewModelScope.launch {
            try {
                val categories = categoryRepository.getCategories().map {
                    ProductCategoryContent(
                        id = it.id.toString(),
                        labelResId = R.string.all,
                        label = it.name,
                        parentCategoryId = it.parentCategoryId?.toString()
                    )
                }
                _uiState.update {
                    it.copy(
                        categories = listOf(
                            ProductCategoryContent(
                                "all",
                                R.string.all
                            )
                        ) + categories
                    )
                }
                fillVisiblePage(replace = true)
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (error: Exception) {
                _uiState.update {
                    it.copy(
                        isLoading = false,
                        isRefreshing = false,
                        errorMessage = errorMessageFor(error)
                    )
                }
            }
        }
    }

    /** Solicita diez coincidencias adicionales cuando se alcanza el final de la lista. */
    fun loadMoreProducts() {
        if (_uiState.value.isLoading || _uiState.value.isRefreshing ||
            _uiState.value.isLoadingMore || !_uiState.value.hasMoreProducts
        ) return
        visibleProductLimit += 10
        requestFilteredPage()
    }

    /** Reintenta una página sin descartar los productos que ya se muestran. */
    fun retryMoreProducts() {
        requestFilteredPage()
    }

    private fun requestFilteredPage() {
        productsJob?.cancel()
        _uiState.update { it.copy(isLoadingMore = true, loadMoreError = null) }
        productsJob = viewModelScope.launch {
            try {
                fillVisiblePage()
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (error: Exception) {
                _uiState.update {
                    it.copy(
                        isLoadingMore = false,
                        isLoading = false,
                        loadMoreError = errorMessageFor(error)
                    )
                }
            }
        }
    }

    /**
     * Descarga páginas hasta llenar el límite visible. Se acumulan aparte y se publican juntas al final,
     * así una recarga no vacía el catálogo mientras llegan los productos nuevos.
     *
     * @param replace Empieza desde cero en vez de continuar los productos ya descargados.
     */
    private suspend fun fillVisiblePage(replace: Boolean = false) {
        var loaded = if (replace) emptyList() else _uiState.value.products
        // La búsqueda examina páginas sucesivas: una coincidencia no queda oculta por estar más adelante.
        while (hasMoreSourceProducts &&
            filterProducts(_uiState.value.copy(products = loaded)).size < visibleProductLimit
        ) {
            val page = productRepository.getProductsPage(productCursor)
            if (page.isNotEmpty()) productCursor = page.last().id
            hasMoreSourceProducts = page.size == 10
            loaded = loaded + page.filter { it.isActive }
        }
        _uiState.update { current ->
            val matches = filterProducts(current.copy(products = loaded))
            current.copy(
                products = loaded,
                filteredProducts = matches.take(visibleProductLimit),
                isLoading = false,
                isRefreshing = false,
                isLoadingMore = false,
                hasMoreProducts = matches.size > visibleProductLimit || hasMoreSourceProducts,
                loadMoreError = null
            )
        }
    }

    private fun errorMessageFor(error: Throwable): Int = when (error) {
        is ConnectException -> R.string.catalog_connection_error
        is SocketTimeoutException -> R.string.catalog_timeout_error
        else -> R.string.catalog_load_error
    }

    /** Actualiza la búsqueda y sigue consultando hasta encontrar coincidencias suficientes. */
    fun onSearchTextChange(searchText: String) {
        visibleProductLimit = 10
        _uiState.update { it.copy(searchText = searchText) }
        // Durante una recarga, la propia recarga aplica el filtro nuevo al terminar.
        if (!_uiState.value.isLoading && !_uiState.value.isRefreshing) requestFilteredPage()
    }

    /** Cambia la categoría sin limitar la búsqueda a los productos ya descargados. */
    fun onCategoryChange(categoryId: String) {
        visibleProductLimit = 10
        _uiState.update { it.copy(selectedCategoryId = categoryId) }
        if (!_uiState.value.isLoading && !_uiState.value.isRefreshing) requestFilteredPage()
    }

    /** Aplica la categoría seleccionada, sus descendientes y la consulta de texto al mismo catálogo. */
    private fun filterProducts(state: CreateReviewState): List<ProductInfo> {
        val parentCategories = state.categories.associate { it.id to it.parentCategoryId }
        val query = state.searchText.trim()

        return state.products.filter { product ->
            val matchesCategory = matchesSelectedCategory(
                product.categoryId.toString(),
                state.selectedCategoryId,
                parentCategories
            )
            val matchesSearch = query.isBlank() ||
                product.name.contains(
                    query,
                    ignoreCase = true
                ) ||
                product.model?.contains(
                    query,
                    ignoreCase = true
                ) == true ||
                product.description?.contains(
                    query,
                    ignoreCase = true
                ) == true

            matchesCategory && matchesSearch
        }
    }

    /** Recorre los padres una sola vez y detiene los ciclos de una jerarquía inconsistente. */
    private fun matchesSelectedCategory(
        productCategoryId: String,
        selectedCategoryId: String,
        parentCategories: Map<String, String?>
    ): Boolean {
        var categoryId: String? = productCategoryId
        val visitedCategoryIds = mutableSetOf<String>()
        var matchesCategory = selectedCategoryId == "all"

        while (categoryId != null && visitedCategoryIds.add(categoryId)) {
            if (categoryId == selectedCategoryId) matchesCategory = true
            categoryId = parentCategories[categoryId]
        }
        return matchesCategory
    }
}
