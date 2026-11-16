package com.example.devicersapp.ui.screens.product

import android.util.Log
import com.example.devicersapp.data.ai.ContentModerationRepository
import com.example.devicersapp.data.ai.ProductChatMessage
import com.example.devicersapp.data.ai.ProductChatRepository
import com.example.devicersapp.data.ai.ReviewSummaryRepository
import com.example.devicersapp.data.repository.ProductRepository
import com.example.devicersapp.data.repository.ReviewRepository
import com.example.devicersapp.data.repository.UserRepository
import com.example.devicersapp.data.utils.Utils

import com.example.devicersapp.R
import androidx.compose.ui.unit.Dp
import com.example.devicersapp.ui.utils.adaptive.AppWindowSize
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.flow.asStateFlow
import retrofit2.HttpException
import kotlinx.coroutines.launch
import javax.inject.Inject

/** Consulta en la fuente seleccionada el producto y todas sus reseñas visibles con sus autores. */
@HiltViewModel
class ProductViewModel @Inject constructor(
    private val products: ProductRepository,
    private val reviewRepository: ReviewRepository,
    private val users: UserRepository,
    private val summaries: ReviewSummaryRepository,
    private val chat: ProductChatRepository,
    private val moderation: ContentModerationRepository
) : ViewModel() {
    private val _uiState = MutableStateFlow(
        ProductState(
            isSummaryAvailable = summaries.isAvailable,
            isChatAvailable = chat.isAvailable
        )
    )
    val uiState: StateFlow<ProductState> = _uiState.asStateFlow()
    private var loadJob: Job? = null
    private var summaryJob: Job? = null
    private var chatJob: Job? = null

    /** Centra el detalle y su resumen de calificaciones sin recargar el producto. */
    fun onWindowWidthChanged(windowWidth: Dp) {
        val windowSize = AppWindowSize.fromWidth(windowWidth)
        val contentWidthFraction = when (windowSize) {
            AppWindowSize.Compact -> 1f
            AppWindowSize.Intermediate -> 0.9f
            AppWindowSize.Large -> 0.8f
        }
        val ratingScreenWidthFraction = when (windowSize) {
            AppWindowSize.Compact -> 1f
            AppWindowSize.Intermediate -> 0.6f
            AppWindowSize.Large -> 0.4f
        }
        _uiState.update {
            it.copy(
                windowSize = windowSize,
                contentWidthFraction = contentWidthFraction,
                // El resumen está dentro del detalle: convierte su ancho de pantalla al ancho del padre.
                ratingWidthFraction = ratingScreenWidthFraction / contentWidthFraction
            )
        }
    }

    /** Renueva el detalle; una consulta fallida no se presenta como ausencia de reseñas. */
    fun loadProduct(productId: Int) {
        loadJob?.cancel()
        // Evita aplicar al nuevo producto una respuesta pendiente del anterior.
        summaryJob?.cancel()
        chatJob?.cancel()
        _uiState.update {
            ProductState(
                windowSize = it.windowSize,
                contentWidthFraction = it.contentWidthFraction,
                ratingWidthFraction = it.ratingWidthFraction,
                isSummaryAvailable = summaries.isAvailable,
                isChatAvailable = chat.isAvailable,
                isLoading = true
            )
        }
        loadJob = viewModelScope.launch {
            try {
                val product = products.getProductById(productId).getOrThrow()
                val records = reviewRepository.getReviewsByProduct(productId).getOrThrow().filter { it.isActive }
                val authors = users.getByIds(records.map { it.userId }.toSet())
                val reviews = records.map {
                    it.copy(
                        article = product,
                        user = checkNotNull(authors[it.userId])
                    )
                }
                    .sortedByDescending { java.time.Instant.parse(it.createdAt) }
                // Las tiendas solo las usa el chat; si fallan, el producto se muestra igual.
                val stores = try {
                    products.getStores(productId).filter { !(it.productUrl ?: it.websiteUrl).isNullOrBlank() }
                } catch (e: CancellationException) {
                    throw e
                } catch (e: Exception) {
                    emptyList()
                }
                _uiState.update {
                    it.copy(
                        product = product,
                        reviews = reviews,
                        stores = stores,
                        isLoading = false
                    )
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _uiState.update {
                    it.copy(
                        isLoading = false,
                        errorMessageResId = R.string.remote_product_load_error
                    )
                }
            }
        }
    }

    /** Comprueba en la fuente activa si la persona ya reseñó el artículo antes de navegar. */
    fun onRateProduct(onAllowed: (Int) -> Unit) {
        val current = _uiState.value
        val productId = current.product?.id ?: return
        if (current.isCheckingReview) return
        _uiState.update {
            it.copy(
                isCheckingReview = true,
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
                    productId = productId
                ).getOrThrow()
                check(Utils.getCurrentUserId() == uid)
                if (_uiState.value.product?.id != productId) return@launch
                _uiState.update {
                    it.copy(
                        isCheckingReview = false,
                        reviewCheckErrorResId = R.string.review_already_exists.takeIf { exists }
                    )
                }
                if (!exists) onAllowed(productId)
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (error: Exception) {
                if (_uiState.value.product?.id != productId) return@launch
                _uiState.update {
                    it.copy(
                        isCheckingReview = false,
                        reviewCheckErrorResId = R.string.review_check_error
                    )
                }
            }
        }
    }

    /** Solicita a Gemini un resumen de las reseñas cargadas sin afectar el detalle del producto. */
    fun summarizeReviews() {
        val state = _uiState.value
        val product = state.product ?: return
        if (state.isSummaryLoading || !state.isSummaryAvailable) return

        _uiState.update {
            it.copy(
                isSummaryLoading = true,
                summaryFailed = false
            )
        }
        summaryJob = viewModelScope.launch {
            summaries.summarize(
                productName = product.name,
                reviews = state.reviews
            ).onSuccess { summary ->
                _uiState.update {
                    it.copy(
                        isSummaryLoading = false,
                        reviewSummary = summary
                    )
                }
            }.onFailure { error ->
                // El detalle de la API queda en Logcat; la interfaz ofrece reintentar.
                val detail = (error as? HttpException)?.response()?.errorBody()?.string()
                Log.w(
                    TAG,
                    "No se pudo generar el resumen: ${error.message} ${detail.orEmpty()}",
                    error
                )
                _uiState.update {
                    it.copy(
                        isSummaryLoading = false,
                        summaryFailed = true
                    )
                }
            }
        }
    }

    /** Abre el panel del chat; la conversación se conserva mientras se siga en el mismo producto. */
    fun openChat() {
        _uiState.update { it.copy(isChatOpen = true) }
    }

    /** Cierra el panel del chat sin borrar la conversación. */
    fun closeChat() {
        _uiState.update { it.copy(isChatOpen = false) }
    }

    /** Actualiza la pregunta que se está escribiendo, sin pasar del límite permitido. */
    fun onChatDraftChange(text: String) {
        _uiState.update {
            it.copy(
                chatDraft = text.take(ProductChatRepository.MAX_QUESTION_LENGTH),
                chatErrorResId = null
            )
        }
    }

    /**
     * Envía la pregunta escrita, o [suggestion] si se tocó una pregunta sugerida. La pregunta pasa
     * primero por la misma moderación de las reseñas; luego Gemini responde con las reseñas cargadas.
     */
    fun sendChatQuestion(suggestion: String? = null) {
        val state = _uiState.value
        val product = state.product ?: return
        val question = (suggestion ?: state.chatDraft).trim()
        if (question.isBlank() || state.isChatLoading || !state.isChatAvailable) return
        val history = state.chatMessages

        _uiState.update {
            it.copy(
                isChatLoading = true,
                chatErrorResId = null
            )
        }
        chatJob = viewModelScope.launch {
            if (!moderation.review(question).allowed) {
                _uiState.update {
                    it.copy(
                        isChatLoading = false,
                        chatErrorResId = R.string.product_chat_blocked
                    )
                }
                return@launch
            }
            val userMessage = ProductChatMessage(fromUser = true, text = question)
            _uiState.update {
                it.copy(
                    chatMessages = it.chatMessages + userMessage,
                    chatDraft = if (suggestion == null) "" else it.chatDraft
                )
            }
            chat.ask(
                productName = product.name,
                reviews = state.reviews,
                history = history,
                question = question,
                hasStores = state.stores.isNotEmpty()
            ).onSuccess { answer ->
                _uiState.update {
                    it.copy(
                        chatMessages = it.chatMessages + answer,
                        isChatLoading = false
                    )
                }
            }.onFailure { error ->
                val detail = (error as? HttpException)?.response()?.errorBody()?.string()
                runCatching {
                    Log.w(TAG, "No se pudo responder en el chat: ${error.message} ${detail.orEmpty()}", error)
                }
                // Se quita la pregunta sin respuesta y se devuelve al campo para reintentarla.
                _uiState.update {
                    it.copy(
                        chatMessages = it.chatMessages - userMessage,
                        chatDraft = question,
                        isChatLoading = false,
                        chatErrorResId = R.string.product_chat_error
                    )
                }
            }
        }
    }

    private companion object {
        const val TAG = "ReviewSummary"
    }

}
