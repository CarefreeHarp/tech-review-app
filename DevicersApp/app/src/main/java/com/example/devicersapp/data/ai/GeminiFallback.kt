package com.example.devicersapp.data.ai

import kotlinx.coroutines.delay
import retrofit2.HttpException

/** Modelo que se usa cuando el principal está saturado; es el que Google recomienda en su lugar. */
const val GEMINI_FALLBACK_MODEL = "gemini-3.5-flash-lite"

/** Códigos con los que Gemini indica saturación o límite temporal; vale la pena reintentar. */
private val RETRYABLE_CODES = setOf(429, 500, 503)

/**
 * Llama a Gemini con [model] y, si responde que está saturado, espera un momento y reintenta;
 * si sigue saturado, prueba una vez con [GEMINI_FALLBACK_MODEL]. Cualquier otro error se propaga.
 *
 * @param retryDelayMillis Espera antes del reintento; las pruebas la ponen en cero.
 */
suspend fun GeminiService.generateWithFallback(
    model: String,
    apiKey: String,
    request: GeminiRequest,
    retryDelayMillis: Long = 1_000
): GeminiResponse {
    val attempts = listOf(model, model, GEMINI_FALLBACK_MODEL)
    var lastError: HttpException? = null
    attempts.forEachIndexed { index, attemptModel ->
        try {
            return generateContent(attemptModel, apiKey, request)
        } catch (e: HttpException) {
            if (e.code() !in RETRYABLE_CODES) throw e
            lastError = e
            if (index < attempts.lastIndex) delay(retryDelayMillis)
        }
    }
    throw checkNotNull(lastError)
}
