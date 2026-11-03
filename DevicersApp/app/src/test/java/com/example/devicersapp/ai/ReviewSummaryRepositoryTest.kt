package com.example.devicersapp.ai

import com.example.devicersapp.data.ai.GeminiCandidate
import com.example.devicersapp.data.ai.GeminiContent
import com.example.devicersapp.data.ai.GeminiPart
import com.example.devicersapp.data.ai.GeminiRequest
import com.example.devicersapp.data.ai.GeminiResponse
import com.example.devicersapp.data.ai.GeminiService
import com.example.devicersapp.data.ai.ReviewSummaryRepository
import com.example.devicersapp.ui.models.ReviewInfo
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/** Pruebas de [ReviewSummaryRepository] con un servicio de Gemini falso: nunca se llama a la API real. */
class ReviewSummaryRepositoryTest {

    /** Devuelve siempre [answer] y guarda la última petición para revisarla. */
    private class FakeGeminiService(private val answer: String?) : GeminiService {
        var lastRequest: GeminiRequest? = null
        var calls = 0
        override suspend fun generateContent(model: String, apiKey: String, request: GeminiRequest): GeminiResponse {
            calls++
            lastRequest = request
            return GeminiResponse(listOf(GeminiCandidate(answer?.let { GeminiContent(listOf(GeminiPart(it))) })))
        }
    }

    private fun review(id: Int, rating: Int, body: String) = ReviewInfo(
        id = id, userId = 99, articleId = 1, rating = rating, title = "Título $id", body = body,
        isActive = true, createdAt = "2026-10-01T10:00:00Z", updatedAt = "2026-10-01T10:00:00Z"
    )

    private val reviews = listOf(review(1, 5, "Batería excelente"), review(2, 2, "Se calienta mucho"))

    @Test
    fun summarize_validJson_returnsSummaryProsAndCons() = runBlocking {
        // Arrange
        val service = FakeGeminiService("""{"summary": "Buena batería, pero se calienta.", "pros": ["Batería"], "cons": ["Temperatura"]}""")
        val repository = ReviewSummaryRepository(service, "clave")
        // Act
        val result = repository.summarize("Teléfono", reviews)
        // Assert
        val summary = result.getOrThrow()
        assertEquals("Buena batería, pero se calienta.", summary.summary)
        assertEquals(listOf("Batería"), summary.pros)
        assertEquals(listOf("Temperatura"), summary.cons)
    }

    @Test
    fun summarize_jsonInsideCodeBlock_isParsed() = runBlocking {
        val service = FakeGeminiService("```json\n{\"summary\": \"Resumen\", \"pros\": [], \"cons\": []}\n```")
        val result = ReviewSummaryRepository(service, "clave").summarize("Teléfono", reviews)
        assertEquals("Resumen", result.getOrThrow().summary)
    }

    @Test
    fun summarize_invalidAnswer_returnsFailure() = runBlocking {
        val service = FakeGeminiService("esto no es JSON")
        val result = ReviewSummaryRepository(service, "clave").summarize("Teléfono", reviews)
        assertTrue(result.isFailure)
    }

    @Test
    fun summarize_withoutApiKey_failsWithoutCallingGemini() = runBlocking {
        val service = FakeGeminiService("""{"summary": "x"}""")
        val repository = ReviewSummaryRepository(service, "")
        val result = repository.summarize("Teléfono", reviews)
        assertFalse(repository.isAvailable)
        assertTrue(result.isFailure)
        assertEquals(0, service.calls)
    }

    @Test
    fun buildPrompt_includesReviewsButNotAuthors() {
        val repository = ReviewSummaryRepository(FakeGeminiService(null), "clave")
        val prompt = repository.buildPrompt("Teléfono", reviews)
        assertTrue(prompt.contains("Batería excelente"))
        assertTrue(prompt.contains("(2/5)"))
        // Solo se envían calificación, título y texto: nunca el ID ni el nombre del autor.
        assertFalse(prompt.contains("99"))
    }
}
