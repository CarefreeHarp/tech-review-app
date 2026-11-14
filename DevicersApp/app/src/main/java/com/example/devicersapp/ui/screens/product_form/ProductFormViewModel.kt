package com.example.devicersapp.ui.screens.product_form

import android.net.Uri
import androidx.compose.ui.unit.Dp
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.devicersapp.R
import com.example.devicersapp.data.repository.CategoryRepository
import com.example.devicersapp.data.repository.ProductRepository
import com.example.devicersapp.data.repository.ProductRequestRepository
import com.example.devicersapp.data.repository.StorageRepository
import com.example.devicersapp.data.repository.UserRepository
import com.example.devicersapp.ui.models.ProductDraft
import com.example.devicersapp.ui.utils.adaptive.AppWindowSize
import com.example.devicersapp.ui.utils.search.formatLaunchDate
import com.example.devicersapp.ui.utils.search.isValidLaunchDate
import com.example.devicersapp.ui.utils.search.isoToLaunchDate
import com.example.devicersapp.ui.utils.search.launchDateToIso
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

/**
 * Carga, valida y guarda el producto que edita el administrador.
 *
 * Un mismo formulario cubre tres casos según los argumentos de navegación: sin ninguno crea un producto
 * vacío, con una solicitud precarga sus datos y la marca como aprobada al guardar, y con un producto
 * existente lo edita.
 */
@HiltViewModel
class ProductFormViewModel @Inject constructor(
    private val products: ProductRepository,
    private val requests: ProductRequestRepository,
    private val categories: CategoryRepository,
    private val storage: StorageRepository,
    private val users: UserRepository
) : ViewModel() {
    private val _uiState = MutableStateFlow(ProductFormState())
    val uiState: StateFlow<ProductFormState> = _uiState

    private var productId = 0
    private var requestId: String? = null

    // Evita descartar el borrador cuando la vista vuelve a solicitar la carga con los mismos argumentos.
    private var loadedKey: String? = null

    /** Ajusta los márgenes como el resto de formularios sin descartar el borrador ni interrumpir el guardado. */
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
     * Prepara el formulario para los argumentos recibidos. Se solicita desde la vista porque depende de
     * la ruta de navegación; si ya se cargó con los mismos argumentos no hace nada, para conservar el borrador.
     *
     * @param productId Producto que se edita, o 0 si se crea uno nuevo.
     * @param requestId Solicitud cuyos datos se precargan, o null si no se parte de una.
     */
    fun load(
        productId: Int,
        requestId: String?
    ) {
        val key = "$productId|$requestId"
        if (key == loadedKey && _uiState.value.loaded) return
        this.productId = productId
        this.requestId = requestId
        loadedKey = key
        _uiState.update {
            it.copy(
                loading = true,
                loaded = false,
                loadErrorResId = null
            )
        }
        viewModelScope.launch {
            try {
                // La ruta existe para todos, así que se vuelve a comprobar la marca de administrador.
                if (!users.getAuthenticatedUser().isAdmin) {
                    loadedKey = null
                    _uiState.update {
                        it.copy(
                            loading = false,
                            loadErrorResId = R.string.admin_not_authorized
                        )
                    }
                    return@launch
                }
                val available = categories.getCategories().sortedBy { it.name }
                val base = _uiState.value
                val loadedState = when {
                    productId > 0 -> {
                        val product = products.getProductById(productId).getOrThrow()
                        base.copy(
                            isEditing = true,
                            name = product.name,
                            brand = product.brandName,
                            model = product.model.orEmpty(),
                            description = product.description.orEmpty(),
                            releaseDate = isoToLaunchDate(product.releaseDate),
                            selectedCategoryId = product.categoryId,
                            imageUrl = product.imageUrl?.takeIf { it.isNotBlank() }
                        )
                    }

                    requestId != null -> {
                        val request = requests.getRequestById(requestId).getOrThrow()
                        base.copy(
                            name = request.productName,
                            brand = request.brand.orEmpty(),
                            releaseDate = formatLaunchDate(request.releaseDate.orEmpty()),
                            suggestedCategory = request.category.orEmpty(),
                            // El usuario escribió la categoría como texto libre: solo se preselecciona
                            // si coincide con una categoría real del catálogo.
                            selectedCategoryId = available.firstOrNull {
                                it.name.equals(request.category?.trim(), ignoreCase = true)
                            }?.id,
                            imageUrl = request.imageUrl?.takeIf { it.isNotBlank() }
                        )
                    }

                    else -> base
                }
                _uiState.update {
                    loadedState.copy(
                        categories = available,
                        selectedPhoto = null,
                        loading = false,
                        loaded = true
                    ).withValidation()
                }
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (error: Exception) {
                // Permite que reintentar vuelva a cargar con los mismos argumentos.
                loadedKey = null
                _uiState.update {
                    it.copy(
                        loading = false,
                        loadErrorResId = R.string.product_form_load_error
                    )
                }
            }
        }
    }

    /** Actualiza el nombre del borrador. */
    fun onNameChange(name: String) = edit { copy(name = name) }

    /** Actualiza la marca del borrador. */
    fun onBrandChange(brand: String) = edit { copy(brand = brand) }

    /** Actualiza el modelo del borrador. */
    fun onModelChange(model: String) = edit { copy(model = model) }

    /** Actualiza la descripción del borrador. */
    fun onDescriptionChange(description: String) = edit { copy(description = description) }

    /** Aplica el formato DD / MM / AAAA a lo escrito y vuelve a calcular las validaciones. */
    fun onReleaseDateChange(releaseDate: String) = edit { copy(releaseDate = formatLaunchDate(releaseDate)) }

    /** Selecciona una de las categorías existentes del catálogo. */
    fun onCategorySelected(categoryId: Int) = edit { copy(selectedCategoryId = categoryId) }

    /** Guarda la foto elegida en el borrador; se sube a Storage solo al guardar el producto. */
    fun onPhotoSelected(photo: Uri?) {
        // El selector devuelve null cuando el usuario lo cierra sin elegir una imagen.
        if (photo == null) return
        edit { copy(selectedPhoto = photo) }
    }

    /** Quita la foto, tanto la recién elegida como la que ya tenía el producto o la solicitud. */
    fun onPhotoRemoved() = edit {
        copy(
            selectedPhoto = null,
            imageUrl = null
        )
    }

    /**
     * Sube la foto, si hay una nueva, y guarda el producto. Ante un error conserva el borrador para reintentar;
     * al terminar bien deja el formulario bloqueado mientras la navegación vuelve a la pantalla anterior.
     */
    fun save(onSaved: () -> Unit) {
        val draft = _uiState.value
        if (!draft.canSave || draft.saving) return
        val category = draft.categories.firstOrNull { it.id == draft.selectedCategoryId } ?: return
        _uiState.update {
            it.copy(
                saving = true,
                canSave = false,
                saveErrorResId = null
            )
        }
        viewModelScope.launch {
            try {
                // Una foto nueva reemplaza a la existente; sin selección se conserva la URL que ya tenía.
                val imageUrl = draft.selectedPhoto?.let { storage.uploadProductImage(it).getOrThrow() }
                    ?: draft.imageUrl
                val product = ProductDraft(
                    name = draft.name.trim(),
                    brandName = draft.brand.trim(),
                    model = draft.model.trim().ifBlank { null },
                    description = draft.description.trim().ifBlank { null },
                    categoryId = category.id,
                    categoryName = category.name,
                    releaseDate = launchDateToIso(draft.releaseDate),
                    imageUrl = imageUrl
                )
                if (draft.isEditing) {
                    products.updateProduct(productId, product).getOrThrow()
                } else {
                    products.createProduct(product, requestId).getOrThrow()
                }
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (error: Exception) {
                _uiState.update {
                    it.copy(
                        saving = false,
                        saveErrorResId = R.string.product_form_save_error
                    ).withValidation()
                }
                return@launch
            }
            onSaved()
        }
    }

    /** Aplica un cambio al borrador, ignorándolo mientras se guarda, y recalcula las validaciones. */
    private fun edit(transform: ProductFormState.() -> ProductFormState) {
        _uiState.update { state ->
            if (state.saving) state else state.transform().copy(saveErrorResId = null).withValidation()
        }
    }

    /** Construye un estado consistente sin duplicar las reglas de validación. */
    private fun ProductFormState.withValidation(): ProductFormState {
        // La fecha es opcional, pero si se escribe debe estar completa y existir en el calendario.
        val releaseDateIsValid = releaseDate.isBlank() || isValidLaunchDate(releaseDate)
        return copy(
            showReleaseDateError = releaseDate.filter(Char::isDigit).length == 8 && !releaseDateIsValid,
            canSave = name.isNotBlank() &&
                brand.isNotBlank() &&
                categories.any { it.id == selectedCategoryId } &&
                releaseDateIsValid &&
                !saving
        )
    }
}
