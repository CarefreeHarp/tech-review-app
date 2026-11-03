package com.example.devicersapp.ui.screens.product

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.devicersapp.data.ai.ReviewSummary
import com.example.devicersapp.data.ai.ReviewSummaryRepository
import com.example.devicersapp.ui.models.ReviewInfo
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import retrofit2.HttpException

/** Estado de la tarjeta de resumen con IA del detalle de producto. */
data class ReviewSummaryState(
    val isAvailable: Boolean = false,
    val isLoading: Boolean = false,
    val summary: ReviewSummary? = null,
    val failed: Boolean = false
)

/**
 * Genera el resumen de reseñas solo cuando la persona lo pide. Es independiente de ProductViewModel:
 * si la IA falla, el producto y sus reseñas se siguen mostrando igual.
 */
@HiltViewModel
class ReviewSummaryViewModel @Inject constructor(
    private val summaries: ReviewSummaryRepository
) : ViewModel() {
    private val _uiState = MutableStateFlow(ReviewSummaryState(isAvailable = summaries.isAvailable))
    val uiState: StateFlow<ReviewSummaryState> = _uiState.asStateFlow()

    fun onSummarizeClick(productName: String, reviews: List<ReviewInfo>) {
        if (_uiState.value.isLoading || !_uiState.value.isAvailable) return
        _uiState.update { it.copy(isLoading = true, failed = false) }
        viewModelScope.launch {
            summaries.summarize(productName, reviews)
                .onSuccess { summary -> _uiState.update { it.copy(isLoading = false, summary = summary) } }
                .onFailure { error ->
                    // Deja en Logcat el motivo (por ejemplo, la respuesta de Gemini) para poder diagnosticarlo.
                    val detail = (error as? HttpException)?.response()?.errorBody()?.string()
                    Log.w(TAG, "No se pudo generar el resumen: ${error.message} ${detail.orEmpty()}", error)
                    _uiState.update { it.copy(isLoading = false, failed = true) }
                }
        }
    }

    private companion object {
        const val TAG = "ReviewSummary"
    }
}
