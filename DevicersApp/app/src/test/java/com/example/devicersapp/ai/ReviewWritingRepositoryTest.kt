package com.example.devicersapp.ai

import com.example.devicersapp.data.ai.GeminiCandidate
import com.example.devicersapp.data.ai.GeminiContent
import com.example.devicersapp.data.ai.GeminiPart
import com.example.devicersapp.data.ai.GeminiRequest
import com.example.devicersapp.data.ai.GeminiResponse
import com.example.devicersapp.data.ai.GeminiService
import com.example.devicersapp.data.ai.ReviewText
import com.example.devicersapp.data.ai.ReviewWritingRepository
import com.example.devicersapp.data.ai.GEMINI_FALLBACK_MODEL
import kotlinx.coroutines.runBlocking
import okhttp3.ResponseBody.Companion.toResponseBody
import retrofit2.HttpException
import retrofit2.Response
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/** Pruebas de [ReviewWritingRepository] con un Gemini falso: nunca se llama a la API real. */
class ReviewWritingRepositoryTest {

    /** Devuelve siempre [answer] y cuenta las llamadas. */
    private class FakeGeminiService(private val answer: String?) : GeminiService {
        var calls = 0
        override suspend fun generateContent(model: String, apiKey: String, request: GeminiRequest): GeminiResponse {
            calls++
            return GeminiResponse(listOf(GeminiCandidate(answer?.let { GeminiContent(listOf(GeminiPart(it))) })))
        }
    }

    private val draft = ReviewText(
        title = "buen cel",
        experience = "lo uso hace un mes y la bateria dura todo el dia",
        advantage = "bateria",
        disadvantage = ""
    )

    @Test
    fun improve_validJson_returnsTheRewrittenFields() = runBlocking {
        val service = FakeGeminiService(
            """{"title": "Buen celular", "experience": "Lo uso desde hace un mes y la batería dura todo el día.", "advantage": "Batería duradera", "disadvantage": ""}"""
        )
        val result = ReviewWritingRepository(service, "clave").improve(draft).getOrThrow()
        assertEquals("Buen celular", result.title)
        assertEquals("Lo uso desde hace un mes y la batería dura todo el día.", result.experience)
        assertEquals("Batería duradera", result.advantage)
    }

    @Test
    fun improve_neverInventsAFieldThatWasEmpty() = runBlocking {
        val service = FakeGeminiService(
            """{"title": "Buen celular", "experience": "Texto.", "advantage": "Batería", "disadvantage": "Precio alto"}"""
        )
        val result = ReviewWritingRepository(service, "clave").improve(draft).getOrThrow()
        assertEquals("", result.disadvantage)
    }

    @Test
    fun improve_respectsTheExperienceLimit() = runBlocking {
        val longText = "a".repeat(700)
        val service = FakeGeminiService("""{"title": "T", "experience": "$longText"}""")
        val result = ReviewWritingRepository(service, "clave").improve(draft).getOrThrow()
        assertEquals(ReviewWritingRepository.MAX_EXPERIENCE_CHARS, result.experience.length)
    }

    /** Responde 503 con el modelo principal y contesta bien con el modelo de respaldo. */
    private class OverloadedGeminiService(private val answer: String) : GeminiService {
        val models = mutableListOf<String>()
        override suspend fun generateContent(model: String, apiKey: String, request: GeminiRequest): GeminiResponse {
            models += model
            if (model != GEMINI_FALLBACK_MODEL) {
                throw HttpException(Response.error<Any>(503, "".toResponseBody(null)))
            }
            return GeminiResponse(listOf(GeminiCandidate(GeminiContent(listOf(GeminiPart(answer))))))
        }
    }

    @Test
    fun improve_whenTheModelIsOverloaded_retriesAndUsesTheFallbackModel() = runBlocking {
        val service = OverloadedGeminiService("""{"title": "Buen celular", "experience": "Texto mejorado."}""")
        val repository = ReviewWritingRepository(service, "clave").apply { retryDelayMillis = 0 }
        val result = repository.improve(draft).getOrThrow()
        assertEquals("Texto mejorado.", result.experience)
        // Dos intentos con el modelo principal y uno con el de respaldo.
        assertEquals(3, service.models.size)
        assertEquals(GEMINI_FALLBACK_MODEL, service.models.last())
    }

    @Test
    fun improve_invalidAnswer_fails() = runBlocking {
        val result = ReviewWritingRepository(FakeGeminiService("no es JSON"), "clave").improve(draft)
        assertTrue(result.isFailure)
    }

    @Test
    fun improve_withoutApiKeyOrExperience_failsWithoutCallingGemini() = runBlocking {
        val service = FakeGeminiService("""{"experience": "x"}""")
        val withoutKey = ReviewWritingRepository(service, "")
        assertFalse(withoutKey.isAvailable)
        assertTrue(withoutKey.improve(draft).isFailure)
        assertTrue(ReviewWritingRepository(service, "clave").improve(draft.copy(experience = " ")).isFailure)
        assertEquals(0, service.calls)
    }

    @Test
    fun buildPrompt_includesEveryField() {
        val prompt = ReviewWritingRepository(FakeGeminiService(null), "clave").buildPrompt(draft)
        assertTrue(prompt.contains("buen cel"))
        assertTrue(prompt.contains("la bateria dura todo el dia"))
        assertTrue(prompt.contains("Ventaja: bateria"))
    }
}
