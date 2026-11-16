package com.example.devicersapp.ui.screens.assistant

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.devicersapp.R
import com.example.devicersapp.data.ai.AssistantImageReader
import com.example.devicersapp.data.ai.AssistantMessage
import com.example.devicersapp.data.ai.ContentModerationRepository
import com.example.devicersapp.data.ai.ProductAssistantRepository
import com.example.devicersapp.data.repository.CategoryRepository
import com.example.devicersapp.data.repository.ProductRepository
import com.example.devicersapp.data.repository.ReviewRepository
import com.example.devicersapp.data.repository.UserRepository
import com.example.devicersapp.ui.models.ProductInfo
import com.example.devicersapp.ui.models.ReviewInfo
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import retrofit2.HttpException

/**
 * Conversa con el asistente de productos: carga una vez el catálogo con sus calificaciones y envía
 * cada pregunta, con o sin foto, a Gemini. Las tarjetas se arman con los productos reales del catálogo.
 */
@HiltViewModel
class AssistantViewModel @Inject constructor(
    private val products: ProductRepository,
    private val categories: CategoryRepository,
    private val reviews: ReviewRepository,
    private val users: UserRepository,
    private val assistant: ProductAssistantRepository,
    private val moderation: ContentModerationRepository,
    private val images: AssistantImageReader
) : ViewModel() {
    private val _uiState = MutableStateFlow(AssistantState(isAvailable = assistant.isAvailable))
    val uiState: StateFlow<AssistantState> = _uiState.asStateFlow()
    private var catalog: List<ProductInfo> = emptyList()
    private var reviewsByProduct: Map<Int, List<ReviewInfo>> = emptyMap()

    init {
        loadCatalog()
    }

    /** Lee el catálogo activo, las categorías y las reseñas activas para las calificaciones. */
    fun loadCatalog() {
        _uiState.update { it.copy(isCatalogLoading = true, catalogErrorResId = null) }
        viewModelScope.launch {
            try {
                val categoryNames = categories.getCategories().associate { it.id to it.name }
                reviewsByProduct = reviews.getReviews().getOrThrow().filter { it.isActive }.groupBy { it.articleId }
                catalog = products.getProducts().getOrThrow().map { product ->
                    product.copy(
                        reviews = reviewsByProduct[product.id].orEmpty(),
                        categoryName = product.categoryName.ifBlank { categoryNames[product.categoryId].orEmpty() }
                    )
                }
                _uiState.update {
                    it.copy(
                        isCatalogLoading = false,
                        products = catalog.associateBy { product -> product.id }
                    )
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _uiState.update {
                    it.copy(
                        isCatalogLoading = false,
                        catalogErrorResId = R.string.assistant_catalog_error
                    )
                }
            }
        }
    }

    fun onTextChange(text: String) {
        _uiState.update {
            it.copy(
                inputText = text.take(ProductAssistantRepository.MAX_QUESTION_LENGTH),
                errorResId = null
            )
        }
    }

    /** Prepara el archivo para una foto nueva; si no se puede crear, muestra el error y devuelve null. */
    fun createCameraPhotoUri(): String? = try {
        images.createCameraPhotoUri()
    } catch (e: Exception) {
        _uiState.update { it.copy(errorResId = R.string.assistant_photo_error) }
        null
    }

    fun onPhotoSelected(uri: String?) {
        if (_uiState.value.isSending) return
        _uiState.update { it.copy(selectedPhotoUri = uri, errorResId = null) }
    }

    /**
     * Envía el texto escrito, o [suggestion] si se tocó una pregunta sugerida, junto con la foto
     * elegida. El texto pasa primero por la misma moderación de las reseñas.
     */
    fun send(suggestion: String? = null) {
        val state = _uiState.value
        val question = (suggestion ?: state.inputText).trim()
        val photoUri = if (suggestion == null) state.selectedPhotoUri else null
        if ((question.isBlank() && photoUri == null) || state.isSending || !state.isAvailable) return
        if (state.isCatalogLoading || catalog.isEmpty()) return
        val history = state.messages

        _uiState.update { it.copy(isSending = true, errorResId = null) }
        viewModelScope.launch {
            if (question.isNotBlank() && !moderation.review(question).allowed) {
                _uiState.update { it.copy(isSending = false, errorResId = R.string.product_chat_blocked) }
                return@launch
            }
            val image = try {
                photoUri?.let { images.read(it) }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _uiState.update { it.copy(isSending = false, errorResId = R.string.assistant_photo_error) }
                return@launch
            }
            val userMessage = AssistantMessage(fromUser = true, text = question, imageUri = photoUri)
            _uiState.update {
                it.copy(
                    messages = it.messages + userMessage,
                    inputText = if (suggestion == null) "" else it.inputText,
                    selectedPhotoUri = if (suggestion == null) null else it.selectedPhotoUri
                )
            }
            assistant.ask(
                catalog = catalog,
                history = history,
                question = question,
                image = image
            ).onSuccess { answer ->
                val featured = featuredReviewsFor(answer.productIds)
                _uiState.update {
                    it.copy(
                        messages = it.messages + answer,
                        featuredReviews = it.featuredReviews + featured,
                        isSending = false
                    )
                }
            }.onFailure { error ->
                val detail = (error as? HttpException)?.response()?.errorBody()?.string()
                runCatching { Log.w(TAG, "No se pudo responder: ${error.message} ${detail.orEmpty()}", error) }
                // Se quita el mensaje sin respuesta y se devuelven el texto y la foto para reintentar.
                _uiState.update {
                    it.copy(
                        messages = it.messages - userMessage,
                        inputText = question,
                        selectedPhotoUri = photoUri,
                        isSending = false,
                        errorResId = R.string.assistant_error
                    )
                }
            }
        }
    }

    /** Elige la reseña mejor valorada de cada producto y le agrega su autor; si falla, no muestra ninguna. */
    private suspend fun featuredReviewsFor(productIds: List<Int>): Map<Int, ReviewInfo> {
        val best = productIds.mapNotNull { id ->
            reviewsByProduct[id]
                ?.sortedWith(compareByDescending<ReviewInfo> { it.rating }.thenByDescending { it.likes ?: 0 })
                ?.firstOrNull()
                ?.let { id to it }
        }.toMap()
        if (best.isEmpty()) return emptyMap()
        return try {
            val authors = users.getByIds(best.values.mapNotNull { it.userId }.toSet())
            best.mapValues { (_, review) -> review.copy(user = authors[review.userId]) }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            emptyMap()
        }
    }

    private companion object {
        const val TAG = "ProductAssistant"
    }
}
