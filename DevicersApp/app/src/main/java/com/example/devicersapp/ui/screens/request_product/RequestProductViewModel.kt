package com.example.devicersapp.ui.screens.request_product

import android.net.Uri
import androidx.lifecycle.viewModelScope
import com.example.devicersapp.data.repository.ProductRequestRepository
import com.example.devicersapp.data.repository.StorageRepository
import com.example.devicersapp.data.repository.UserRepository
import com.example.devicersapp.R
import com.example.devicersapp.ui.models.ProductSuggestion
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.launch
import java.util.UUID
import androidx.compose.ui.unit.Dp
import com.example.devicersapp.ui.utils.adaptive.AppWindowSize
import androidx.lifecycle.ViewModel
import dagger.hilt.android.lifecycle.HiltViewModel
import com.example.devicersapp.ui.utils.search.formatLaunchDate
import com.example.devicersapp.ui.utils.search.isValidLaunchDate
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.update
import javax.inject.Inject

/** Gestiona la validación y las acciones de presentación de la solicitud de producto. */
@HiltViewModel
class RequestProductViewModel @Inject constructor(
    private val repository: ProductRequestRepository,
    private val users: UserRepository,
    private val storage: StorageRepository
) : ViewModel() {

    private val _uiState = MutableStateFlow(RequestProductState())
    val uiState: StateFlow<RequestProductState> = _uiState

    private var requestId = UUID.randomUUID().toString()

    /** Ajusta los márgenes como en acceso sin descartar el borrador ni interrumpir el envío. */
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

    /** Confirma en la fuente seleccionada antes de comunicar éxito o ejecutar la navegación. */
    fun submit(onSuccess: () -> Unit = {}) {
        val state = _uiState.value
        if (state.submitting || state.submitted) return
        if (!state.canSendRequest) {
            _uiState.update { it.copy(showValidationErrors = true) }
            return
        }
        _uiState.update {
            it.copy(
                submitting = true,
                canSendRequest = false,
                error = null
            )
        }
        viewModelScope.launch {
            try {
                // La foto es opcional: sin selección la solicitud se guarda con image_url nulo.
                val imageUrl = state.selectedPhoto?.let { photo ->
                    storage.uploadProductRequestImage(
                        requestId,
                        photo
                    ).getOrThrow()
                }
                repository.submit(
                    requestId,
                    users.getAuthenticatedUser().id,
                    ProductSuggestion(
                        productName = state.productName,
                        category = state.category,
                        brand = state.brand,
                        releaseDate = state.releaseDate,
                        imageUrl = imageUrl
                    )
                )
                _uiState.update {
                    it.copy(
                        submitting = false,
                        submitted = true,
                        canSendRequest = false
                    )
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _uiState.update {
                    it.copy(
                        submitting = false,
                        error = R.string.product_request_send_error
                    ).withValidation()
                }
                return@launch
            }
            onSuccess()
        }
    }

    /** Inicia un borrador nuevo sin reutilizar el ID de una solicitud ya enviada. */
    private fun beginEdit(): Boolean {
        if (_uiState.value.submitting) return false
        requestId = UUID.randomUUID().toString()
        _uiState.update {
            it.copy(
                submitted = false,
                error = null
            )
        }
        return true
    }

    /** Actualiza el nombre del producto y revisa si la solicitud ya se puede enviar. */
    fun onProductNameChange(productName: String) {
        if (!beginEdit()) return
        _uiState.update { state -> state.withValidation(productName = productName) }
    }

    /** Actualiza la categoría escrita para el producto solicitado. */
    fun onCategoryChange(category: String) {
        if (!beginEdit()) return
        _uiState.update { it.copy(category = category).withValidation() }
    }

    /** Actualiza la marca escrita para el producto solicitado. */
    fun onBrandChange(brand: String) {
        if (!beginEdit()) return
        _uiState.update { it.copy(brand = brand).withValidation() }
    }

    /** Abre el calendario conservando el borrador de la solicitud. */
    fun openReleaseDatePicker() {
        _uiState.update { it.copy(showReleaseDatePicker = true) }
    }

    /** Cierra el calendario sin alterar la fecha seleccionada. */
    fun closeReleaseDatePicker() {
        _uiState.update { it.copy(showReleaseDatePicker = false) }
    }

    /** Aplica el formato de la fecha y vuelve a calcular sus validaciones. */
    fun onReleaseDateChange(releaseDate: String) {
        if (!beginEdit()) return
        _uiState.update { state ->
            state.withValidation(releaseDate = formatLaunchDate(releaseDate))
                .copy(showReleaseDatePicker = false)
        }
    }

    /** Guarda la foto elegida como parte del borrador; se sube recién al enviar la solicitud. */
    fun onPhotoSelected(photo: Uri?) {
        // El selector devuelve null cuando el usuario lo cierra sin elegir una imagen.
        if (photo == null || !beginEdit()) return
        _uiState.update { it.copy(selectedPhoto = photo).withValidation() }
    }

    /** Quita la foto del borrador sin modificar el resto de los campos. */
    fun onPhotoRemoved() {
        if (!beginEdit()) return
        _uiState.update { it.copy(selectedPhoto = null).withValidation() }
    }

    /** Construye un estado consistente sin duplicar las reglas de validación. */
    private fun RequestProductState.withValidation(
        productName: String = this.productName,
        releaseDate: String = this.releaseDate
    ): RequestProductState {
        // La solicitud necesita al menos el nombre, y la fecha solo se acepta si existe en el calendario.
        val releaseDateIsValid = releaseDate.isBlank() || isValidLaunchDate(releaseDate)

        return copy(
            productName = productName,
            releaseDate = releaseDate,
            isReleaseDateValid = releaseDateIsValid,
            showReleaseDateError = releaseDate.isNotBlank() &&
                releaseDate.filter(Char::isDigit).length == 8 &&
                !releaseDateIsValid,
            canSendRequest = productName.isNotBlank() && releaseDateIsValid && !submitting && !submitted
        )
    }
}
