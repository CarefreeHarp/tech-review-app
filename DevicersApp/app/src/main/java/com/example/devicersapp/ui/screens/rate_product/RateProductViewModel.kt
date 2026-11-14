package com.example.devicersapp.ui.screens.rate_product

import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.*
import com.example.devicersapp.data.ai.ContentModerationRepository
import com.example.devicersapp.data.ai.ReviewText
import com.example.devicersapp.data.ai.ReviewWritingRepository
import com.example.devicersapp.data.repository.*
import com.example.devicersapp.data.location.LocationProvider
import com.example.devicersapp.data.datasource.ReviewAlreadyExistsException
import com.example.devicersapp.data.utils.Utils
import com.example.devicersapp.ui.models.ReviewDraft
import com.example.devicersapp.ui.models.toProductContent
import com.example.devicersapp.R
import androidx.compose.ui.unit.Dp
import com.example.devicersapp.ui.utils.adaptive.AppWindowSize
import androidx.lifecycle.ViewModel
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.update
import javax.inject.Inject

/** Conserva el producto calificado y el contenido que la persona escribe en su reseña. */
@HiltViewModel
class RateProductViewModel @Inject constructor(
    private val products: ProductRepository,
    private val reviews: ReviewRepository,
    private val users: UserRepository,
    private val locationProvider: LocationProvider,
    private val moderation: ContentModerationRepository,
    private val writing: ReviewWritingRepository
) : ViewModel() {

    /** Indica si se ofrece el botón de mejorar redacción; sin clave de Gemini no aparece. */
    val canImproveWriting: Boolean get() = writing.isAvailable

    private val _uiState = MutableStateFlow(RateProductState())
    val uiState: StateFlow<RateProductState> = _uiState

    private var loadJob: Job? = null

    /** Ajusta el formulario sin reiniciar el borrador ni sus operaciones en curso. */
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

    /** Carga el producto solicitado; un ID inválido conserva la respuesta de error de la pantalla. */
    fun loadProduct(productId: Int?) {
        if (_uiState.value.product?.id == productId) return
        loadJob?.cancel()
        _uiState.update {
            RateProductState(
                windowSize = it.windowSize,
                contentWidthFraction = it.contentWidthFraction,
                loading = true
            )
        }
        loadJob = viewModelScope.launch {
            try {
                require(productId != null && productId > 0)
                val product = products.getProductById(productId).getOrThrow().toProductContent()
                _uiState.update {
                    RateProductState(
                        windowSize = it.windowSize,
                        contentWidthFraction = it.contentWidthFraction,
                        product = product
                    )
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _uiState.update {
                    RateProductState(
                        windowSize = it.windowSize,
                        contentWidthFraction = it.contentWidthFraction,
                        error = R.string.rate_product_load_error
                    )
                }
            }
        }
    }

    /** Conserva el borrador si falla la red; evita envíos simultáneos. */
    fun publish() {
        val draft = _uiState.value
        if (draft.saving || draft.published || draft.improving) return
        val productId = draft.product?.id ?: return
        if (draft.rating !in 1..5 || draft.experience.isBlank()) {
            _uiState.update { it.copy(error = R.string.edit_review_validation_error) }
            return
        }
        _uiState.update {
            it.copy(
                saving = true,
                error = null
            )
        }
        viewModelScope.launch {
            try {
                // El switch indica que el usuario quiere compartir su ubicación en esta reseña.
                // El punto se pide al publicar, no al activar el switch, para usar uno reciente.
                // Si no se consigue, no se publica todavía y el formulario conserva lo escrito;
                // el usuario puede reintentar o apagar el switch y publicar sin ubicación.
                val location = if (draft.shareLocation) {
                    locationProvider.getCurrentLocation() ?: run {
                        _uiState.update {
                            it.copy(
                                saving = false,
                                error = R.string.review_location_unavailable
                            )
                        }
                        return@launch
                    }
                } else {
                    null
                }
                val uid = Utils.getCurrentUserId()
                check(uid.isNotBlank())
                val userId = users.getAuthenticatedUser().id
                val body = buildString {
                    append(draft.experience.trim())
                    if (draft.advantage.isNotBlank()) append("\n\nVentajas: ${draft.advantage.trim()}")
                    if (draft.disadvantage.isNotBlank()) append("\n\nDesventajas: ${draft.disadvantage.trim()}")
                }
                // Antes de publicar, Gemini revisa que la reseña no tenga lenguaje ofensivo.
                if (!moderation.review("${draft.title.trim()}\n$body").allowed) {
                    _uiState.update {
                        it.copy(
                            saving = false,
                            error = R.string.review_offensive_content_error
                        )
                    }
                    return@launch
                }
                check(Utils.getCurrentUserId() == uid)
                reviews.createReview(
                    ReviewDraft(
                        userId = userId,
                        articleId = productId,
                        rating = draft.rating,
                        body = body,
                        title = draft.title.trim(),
                        // Sin el switch, el borrador viaja sin coordenadas.
                        location = location
                    )
                ).getOrThrow()
                _uiState.update {
                    it.copy(
                        saving = false,
                        published = true
                    )
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: ReviewAlreadyExistsException) {
                _uiState.update {
                    it.copy(
                        saving = false,
                        error = R.string.review_already_exists
                    )
                }
            } catch (e: Exception) {
                _uiState.update {
                    it.copy(
                        saving = false,
                        error = R.string.rate_product_publish_error
                    )
                }
            }
        }
    }

    /** Activa la ubicación solo después de obtener el permiso solicitado por la vista. */
    fun onShareLocationChange(enabled: Boolean) {
        if (_uiState.value.saving) return
        _uiState.update {
            it.copy(
                shareLocation = enabled,
                error = null
            )
        }
    }

    /** Reescribe el título, la experiencia, la ventaja y la desventaja con redacción profesional. */
    fun improveWriting() {
        val draft = _uiState.value
        if (draft.saving || draft.published || draft.improving) return
        if (draft.experience.isBlank()) {
            _uiState.update { it.copy(error = R.string.review_improve_empty) }
            return
        }
        val original = ReviewText(draft.title, draft.experience, draft.advantage, draft.disadvantage)
        _uiState.update { it.copy(improving = true, error = null) }
        viewModelScope.launch {
            writing.improve(original)
                .onSuccess { improved ->
                    _uiState.update {
                        it.copy(
                            title = improved.title,
                            experience = improved.experience,
                            advantage = improved.advantage,
                            disadvantage = improved.disadvantage,
                            improving = false,
                            textBeforeImprovement = original
                        )
                    }
                }
                .onFailure {
                    _uiState.update { it.copy(improving = false, error = R.string.review_improve_error) }
                }
        }
    }

    /** Devuelve el formulario al texto que tenía antes de la última mejora. */
    fun undoImproveWriting() {
        val previous = _uiState.value.textBeforeImprovement ?: return
        if (_uiState.value.saving) return
        _uiState.update {
            it.copy(
                title = previous.title,
                experience = previous.experience,
                advantage = previous.advantage,
                disadvantage = previous.disadvantage,
                textBeforeImprovement = null
            )
        }
    }

    /** Actualiza la cantidad de estrellas seleccionadas para el producto. */
    fun onRatingChange(rating: Int) {
        if (_uiState.value.saving) return
        _uiState.update { it.copy(rating = rating) }
    }

    /** Actualiza el título con el que se encabeza la reseña. */
    fun onTitleChange(title: String) {
        if (_uiState.value.saving) return
        _uiState.update { it.copy(title = title) }
    }

    /** Actualiza el relato de la experiencia con el producto. */
    fun onExperienceChange(experience: String) {
        if (_uiState.value.saving) return
        _uiState.update { it.copy(experience = experience) }
    }

    /** Actualiza la ventaja destacada del producto. */
    fun onAdvantageChange(advantage: String) {
        if (_uiState.value.saving) return
        _uiState.update { it.copy(advantage = advantage) }
    }

    /** Actualiza la desventaja destacada del producto. */
    fun onDisadvantageChange(disadvantage: String) {
        if (_uiState.value.saving) return
        _uiState.update { it.copy(disadvantage = disadvantage) }
    }

    /** Solicita calificar otro producto distinto al que se muestra. */
    fun onChangeProduct() {
        // TODO: Implementar la selección de otro producto.
    }
}
