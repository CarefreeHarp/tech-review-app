package com.example.devicersapp.ai

import com.example.devicersapp.data.ai.GeminiCandidate
import com.example.devicersapp.data.ai.GeminiContent
import com.example.devicersapp.data.ai.GeminiPart
import com.example.devicersapp.data.ai.GeminiRequest
import com.example.devicersapp.data.ai.GeminiResponse
import com.example.devicersapp.data.ai.GeminiService
import com.example.devicersapp.data.ai.ProductChatMessage
import com.example.devicersapp.data.ai.ProductChatRepository
import com.example.devicersapp.ui.models.ReviewInfo
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/** Pruebas de [ProductChatRepository] con un Gemini falso: nunca se llama a la API real. */
class ProductChatRepositoryTest {

    /** Devuelve siempre [answer] y guarda la última instrucción recibida. */
    private class FakeGeminiService(private val answer: String?) : GeminiService {
        var lastPrompt = ""
        override suspend fun generateContent(model: String, apiKey: String, request: GeminiRequest): GeminiResponse {
            lastPrompt = request.contents.first().parts.first().text.orEmpty()
            return GeminiResponse(listOf(GeminiCandidate(answer?.let { GeminiContent(listOf(GeminiPart(it))) })))
        }
    }

    private fun review(id: Int, rating: Int, body: String) = ReviewInfo(
        id = id,
        userId = id,
        articleId = 1,
        rating = rating,
        title = null,
        body = body,
        isActive = true,
        createdAt = "2026-11-01T00:00:00Z",
        updatedAt = "2026-11-01T00:00:00Z"
    )

    private val reviews = listOf(
        review(10, 5, "La batería dura todo el día."),
        review(11, 2, "Jugando la batería baja en 5 horas.")
    )

    private suspend fun ask(
        service: GeminiService,
        question: String = "¿Cómo es la batería?",
        hasStores: Boolean = true,
        history: List<ProductChatMessage> = emptyList()
    ) = ProductChatRepository(service, "clave").apply { retryDelayMillis = 0 }
        .ask("Galaxy S25", reviews, history, question, hasStores)

    @Test
    fun ask_validJson_returnsAnswerWithCitedReviews() = runBlocking {
        val service = FakeGeminiService("""{"answer": "Depende del uso.", "review_ids": [10, 11], "show_stores": false}""")
        val answer = ask(service).getOrThrow()
        assertFalse(answer.fromUser)
        assertEquals("Depende del uso.", answer.text)
        assertEquals(listOf(10, 11), answer.citedReviewIds)
        assertFalse(answer.showStores)
    }

    @Test
    fun ask_discardsReviewIdsThatDoNotExist() = runBlocking {
        val service = FakeGeminiService("""{"answer": "Sí.", "review_ids": [10, 99, 10], "show_stores": false}""")
        assertEquals(listOf(10), ask(service).getOrThrow().citedReviewIds)
    }

    @Test
    fun ask_removesLinksWrittenByTheAi() = runBlocking {
        val service = FakeGeminiService("""{"answer": "Cómpralo en https://tienda-falsa.com/oferta ya.", "review_ids": [], "show_stores": true}""")
        val text = ask(service).getOrThrow().text
        assertFalse(text.contains("http"))
        assertEquals("Cómpralo en ya.", text)
    }

    @Test
    fun ask_showsStoresOnlyWhenTheProductHasStores() = runBlocking {
        val json = """{"answer": "Abajo están las tiendas.", "review_ids": [], "show_stores": true}"""
        assertTrue(ask(FakeGeminiService(json), hasStores = true).getOrThrow().showStores)
        assertFalse(ask(FakeGeminiService(json), hasStores = false).getOrThrow().showStores)
    }

    @Test
    fun ask_promptHasReviewIdsAndHistoryButNoAuthorData() = runBlocking {
        val service = FakeGeminiService("""{"answer": "Ok.", "review_ids": [], "show_stores": false}""")
        ask(service, history = listOf(ProductChatMessage(fromUser = true, text = "¿Y para fotos?")))
        assertTrue(service.lastPrompt.contains("[ID 10] (5/5)"))
        assertTrue(service.lastPrompt.contains("Persona: ¿Y para fotos?"))
        assertFalse(service.lastPrompt.contains("userId"))
    }

    @Test
    fun ask_invalidJsonOrEmptyAnswer_returnsFailure() = runBlocking {
        assertTrue(ask(FakeGeminiService("no es json")).isFailure)
        assertTrue(ask(FakeGeminiService("""{"answer": "  "}""")).isFailure)
        assertTrue(ask(FakeGeminiService(null)).isFailure)
    }

    @Test
    fun ask_blankQuestionOrMissingKey_returnsFailure() = runBlocking {
        val service = FakeGeminiService("""{"answer": "Ok."}""")
        assertTrue(ask(service, question = "  ").isFailure)
        val noKey = ProductChatRepository(service, "")
        assertFalse(noKey.isAvailable)
        assertTrue(noKey.ask("X", reviews, emptyList(), "¿Hola?", false).isFailure)
    }
}
