package com.example.devicersapp.ai

import com.example.devicersapp.data.ai.ContentModerationRepository
import com.example.devicersapp.data.ai.GeminiCandidate
import com.example.devicersapp.data.ai.GeminiContent
import com.example.devicersapp.data.ai.GeminiPart
import com.example.devicersapp.data.ai.GeminiPromptFeedback
import com.example.devicersapp.data.ai.GeminiRequest
import com.example.devicersapp.data.ai.GeminiResponse
import com.example.devicersapp.data.ai.GeminiService
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/** Pruebas de [ContentModerationRepository] con un Gemini falso: nunca se llama a la API real. */
class ContentModerationRepositoryTest {

    /** Devuelve siempre [answer], o lanza [error] si se indica, y cuenta las llamadas. */
    private class FakeGeminiService(
        private val answer: String?,
        private val error: Exception? = null
    ) : GeminiService {
        var calls = 0
        var lastRequest: GeminiRequest? = null
        override suspend fun generateContent(model: String, apiKey: String, request: GeminiRequest): GeminiResponse {
            calls++
            lastRequest = request
            error?.let { throw it }
            return GeminiResponse(listOf(GeminiCandidate(answer?.let { GeminiContent(listOf(GeminiPart(it))) })))
        }
    }

    @Test
    fun review_offensiveText_isRejectedWithReason() = runBlocking {
        val service = FakeGeminiService("""{"allowed": false, "reason": "Contiene insultos"}""")
        val result = ContentModerationRepository(service, "clave").review("texto ofensivo")
        assertFalse(result.allowed)
        assertEquals("Contiene insultos", result.reason)
    }

    @Test
    fun review_cleanText_isAllowed() = runBlocking {
        val service = FakeGeminiService("```json\n{\"allowed\": true}\n```")
        val result = ContentModerationRepository(service, "clave").review("La batería dura poco")
        assertTrue(result.allowed)
    }

    @Test
    fun review_blockedBySafetyFilters_isRejected() = runBlocking {
        // Gemini puede negarse a responder textos muy ofensivos; eso cuenta como rechazo.
        val blockedPrompt = object : GeminiService {
            override suspend fun generateContent(model: String, apiKey: String, request: GeminiRequest) =
                GeminiResponse(promptFeedback = GeminiPromptFeedback(blockReason = "SAFETY"))
        }
        val blockedAnswer = object : GeminiService {
            override suspend fun generateContent(model: String, apiKey: String, request: GeminiRequest) =
                GeminiResponse(listOf(GeminiCandidate(content = null, finishReason = "SAFETY")))
        }
        assertFalse(ContentModerationRepository(blockedPrompt, "clave").review("texto").allowed)
        assertFalse(ContentModerationRepository(blockedAnswer, "clave").review("texto").allowed)
    }

    @Test
    fun review_sendsSafetySettingsSoTheModeratorCanReadTheText() = runBlocking {
        val service = FakeGeminiService("""{"allowed": true}""")
        ContentModerationRepository(service, "clave").review("texto")
        assertTrue(service.lastRequest?.safetySettings.orEmpty().all { it.threshold == "BLOCK_NONE" })
        assertTrue(service.lastRequest?.safetySettings.orEmpty().isNotEmpty())
    }

    @Test
    fun review_geminiFails_letsThePostGoThrough() = runBlocking {
        val service = FakeGeminiService(answer = null, error = IllegalStateException("sin red"))
        val result = ContentModerationRepository(service, "clave").review("texto")
        assertTrue(result.allowed)
    }

    @Test
    fun review_invalidAnswer_letsThePostGoThrough() = runBlocking {
        val service = FakeGeminiService("no es JSON")
        assertTrue(ContentModerationRepository(service, "clave").review("texto").allowed)
    }

    @Test
    fun review_withoutApiKey_allowsWithoutCallingGemini() = runBlocking {
        val service = FakeGeminiService("""{"allowed": false}""")
        val repository = ContentModerationRepository(service, "")
        assertTrue(repository.review("texto").allowed)
        assertFalse(repository.isAvailable)
        assertEquals(0, service.calls)
    }

    @Test
    fun buildPrompt_includesTheTextAndLimitsItsLength() {
        val repository = ContentModerationRepository(FakeGeminiService(null), "clave")
        val prompt = repository.buildPrompt("Hola " + "a".repeat(5000))
        assertTrue(prompt.contains("Hola "))
        assertTrue(prompt.length < 5000)
    }
}
