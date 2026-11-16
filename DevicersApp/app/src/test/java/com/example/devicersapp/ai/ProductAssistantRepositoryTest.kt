package com.example.devicersapp.ai

import com.example.devicersapp.data.ai.AssistantImage
import com.example.devicersapp.data.ai.GeminiCandidate
import com.example.devicersapp.data.ai.GeminiContent
import com.example.devicersapp.data.ai.GeminiPart
import com.example.devicersapp.data.ai.GeminiRequest
import com.example.devicersapp.data.ai.GeminiResponse
import com.example.devicersapp.data.ai.GeminiService
import com.example.devicersapp.data.ai.ProductAssistantRepository
import com.example.devicersapp.ui.models.ProductInfo
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/** Pruebas de [ProductAssistantRepository] con un Gemini falso: nunca se llama a la API real. */
class ProductAssistantRepositoryTest {

    /** Devuelve siempre [answer] y guarda la última petición recibida. */
    private class FakeGeminiService(private val answer: String?) : GeminiService {
        var lastRequest: GeminiRequest? = null
        override suspend fun generateContent(model: String, apiKey: String, request: GeminiRequest): GeminiResponse {
            lastRequest = request
            return GeminiResponse(listOf(GeminiCandidate(answer?.let { GeminiContent(listOf(GeminiPart(it))) })))
        }
    }

    private fun product(id: Int, name: String, brand: String) = ProductInfo(
        id = id,
        categoryId = 1,
        brandId = null,
        name = name,
        model = null,
        description = null,
        imageUrl = null,
        releaseDate = null,
        specifications = null,
        isActive = true,
        createdAt = "2026-11-01T00:00:00Z",
        updatedAt = "2026-11-01T00:00:00Z",
        brandName = brand,
        categoryName = "Celulares"
    )

    private val catalog = listOf(
        product(1, "iPhone 15 Pro", "Apple"),
        product(2, "Galaxy S25", "Samsung")
    )

    private val photo = AssistantImage("image/jpeg", "QUJD")

    private suspend fun ask(
        service: GeminiService,
        question: String = "¿Qué celular es este?",
        image: AssistantImage? = photo
    ) = ProductAssistantRepository(service, "clave").apply { retryDelayMillis = 0 }
        .ask(catalog, emptyList(), question, image)

    @Test
    fun ask_validJson_returnsAnswerWithCatalogProducts() = runBlocking {
        val service = FakeGeminiService("""{"answer": "Parece un iPhone 15 Pro.", "product_ids": [1, 2]}""")
        val answer = ask(service).getOrThrow()
        assertFalse(answer.fromUser)
        assertEquals("Parece un iPhone 15 Pro.", answer.text)
        assertEquals(listOf(1, 2), answer.productIds)
    }

    @Test
    fun ask_discardsProductsThatAreNotInTheCatalog() = runBlocking {
        val service = FakeGeminiService("""{"answer": "Estos se parecen.", "product_ids": [99, 2, 2]}""")
        assertEquals(listOf(2), ask(service).getOrThrow().productIds)
    }

    @Test
    fun ask_sendsThePhotoAsASecondPart() = runBlocking {
        val service = FakeGeminiService("""{"answer": "Ok.", "product_ids": []}""")
        ask(service)
        val parts = service.lastRequest!!.contents.first().parts
        assertEquals(2, parts.size)
        assertEquals("image/jpeg", parts[1].inlineData?.mimeType)
        assertEquals("QUJD", parts[1].inlineData?.data)
        assertNull(parts[1].text)
    }

    @Test
    fun ask_withoutPhoto_sendsOnlyText() = runBlocking {
        val service = FakeGeminiService("""{"answer": "Ok.", "product_ids": []}""")
        ask(service, question = "Un celular con buena cámara", image = null)
        assertEquals(1, service.lastRequest!!.contents.first().parts.size)
    }

    @Test
    fun ask_promptListsTheCatalogWithIds() = runBlocking {
        val service = FakeGeminiService("""{"answer": "Ok.", "product_ids": []}""")
        ask(service)
        val prompt = service.lastRequest!!.contents.first().parts.first().text.orEmpty()
        assertTrue(prompt.contains("[ID 1] iPhone 15 Pro – marca Apple, categoría Celulares"))
        assertTrue(prompt.contains("[ID 2] Galaxy S25"))
    }

    @Test
    fun ask_removesLinksWrittenByTheAi() = runBlocking {
        val service = FakeGeminiService("""{"answer": "Míralo en www.tienda.com hoy.", "product_ids": [1]}""")
        assertEquals("Míralo en hoy.", ask(service).getOrThrow().text)
    }

    @Test
    fun ask_withoutQuestionOrPhoto_orWithoutKey_fails() = runBlocking {
        val service = FakeGeminiService("""{"answer": "Ok."}""")
        assertTrue(ask(service, question = " ", image = null).isFailure)
        val noKey = ProductAssistantRepository(service, "")
        assertFalse(noKey.isAvailable)
        assertTrue(noKey.ask(catalog, emptyList(), "Hola", null).isFailure)
    }

    @Test
    fun ask_invalidResponse_fails() = runBlocking {
        assertTrue(ask(FakeGeminiService("no es json")).isFailure)
        assertTrue(ask(FakeGeminiService(null)).isFailure)
    }
}
