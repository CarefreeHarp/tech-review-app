package com.example.devicersapp.data.ai

import android.util.Log
import com.google.gson.Gson
import com.google.gson.JsonParseException
import javax.inject.Inject
import javax.inject.Named
import kotlinx.coroutines.CancellationException
import retrofit2.HttpException

/** Resultado de revisar un texto antes de publicarlo. */
data class ModerationResult(
    val allowed: Boolean,
    val reason: String? = null
)

/**
 * Revisa con Gemini si una reseña tiene groserías, insultos o lenguaje ofensivo antes de publicarla.
 * Reutiliza el mismo servicio y la misma clave del resumen de reseñas.
 *
 * Si no hay clave o Gemini falla, deja publicar: la revisión es una ayuda y no debe bloquear la app.
 */
class ContentModerationRepository @Inject constructor(
    private val service: GeminiService,
    @param:Named(ReviewSummaryRepository.GEMINI_API_KEY) private val apiKey: String
) {
    /** Espera antes de reintentar cuando Gemini está saturado; las pruebas la ponen en cero. */
    internal var retryDelayMillis: Long = 1_000

    /** Indica si hay clave configurada; sin ella no se revisa nada. */
    val isAvailable: Boolean get() = apiKey.isNotBlank()

    /** Devuelve si el texto se puede publicar; ante cualquier error responde que sí. */
    suspend fun review(text: String): ModerationResult {
        if (!isAvailable || text.isBlank()) return ModerationResult(allowed = true)
        return try {
            val request = GeminiRequest(
                contents = listOf(GeminiContent(listOf(GeminiPart(buildPrompt(text))))),
                generationConfig = GeminiGenerationConfig(temperature = 0.0),
                // El moderador necesita leer el texto ofensivo para juzgarlo, así que no se filtra.
                safetySettings = SAFETY_CATEGORIES.map { GeminiSafetySetting(it, "BLOCK_NONE") }
            )
            val response = service.generateWithFallback(ReviewSummaryRepository.MODEL, apiKey, request, retryDelayMillis)
            val candidate = response.candidates?.firstOrNull()
            // Si aun así Gemini bloquea el texto por seguridad, el contenido es ofensivo.
            if (response.promptFeedback?.blockReason != null || candidate?.finishReason in BLOCKED_REASONS) {
                return ModerationResult(allowed = false, reason = "Gemini bloqueó el texto por contenido sensible.")
            }
            val answer = candidate?.content?.parts?.firstOrNull()?.text
            parse(checkNotNull(answer) { "Gemini no devolvió texto." }).also { result ->
                runCatching { Log.d(TAG, "Resultado de la revisión: $result") }
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            // Se deja en Logcat el motivo (por ejemplo, la respuesta HTTP de Gemini) para diagnosticarlo.
            // runCatching evita fallar en las pruebas unitarias, donde Log no está disponible.
            val detail = (e as? HttpException)?.response()?.errorBody()?.string()
            runCatching { Log.w(TAG, "No se pudo revisar el texto: ${e.message} ${detail.orEmpty()}", e) }
            ModerationResult(allowed = true)
        }
    }

    /** Arma la instrucción en español; el texto se limita para no gastar tokens de más. */
    internal fun buildPrompt(text: String): String = buildString {
        appendLine("Eres el moderador de una app colombiana de reseñas de productos tecnológicos.")
        appendLine("Decide si la reseña se puede publicar. Sé estricto con el lenguaje malsonante.")
        appendLine("NO se permite, aunque vaya dirigido al producto o se use como exclamación:")
        appendLine("- Groserías, palabrotas o vulgaridades (por ejemplo: mierda, puta, perra, marica, hijueputa,")
        appendLine("  gonorrea, malparido, verga, culo, maldito, carajo), también escritas con símbolos,")
        appendLine("  números o letras cambiadas (p3rr4, m13rd4, h.p.).")
        appendLine("- Insultos o ataques a personas o grupos, lenguaje discriminatorio, sexual explícito o amenazas.")
        appendLine("SÍ se permiten las críticas duras al producto escritas sin ese lenguaje (\"es pésimo\", \"no sirve\").")
        appendLine("Revisa el título y el texto por igual.")
        appendLine("Responde únicamente con un JSON con esta forma exacta:")
        appendLine("""{"allowed": true o false, "reason": "motivo corto en español si no se permite"}""")
        appendLine()
        appendLine("Reseña:")
        append(text.take(MAX_TEXT_CHARS))
    }

    /** Convierte la respuesta en el resultado; tolera bloques ```json alrededor. */
    internal fun parse(text: String): ModerationResult {
        val json = text.trim().removePrefix("```json").removePrefix("```").removeSuffix("```").trim()
        val raw = try {
            Gson().fromJson(json, RawModeration::class.java)
        } catch (e: JsonParseException) {
            throw IllegalStateException("La respuesta de Gemini no es un JSON válido.", e)
        }
        val allowed = checkNotNull(raw?.allowed) { "La respuesta de Gemini no indica si se permite." }
        return ModerationResult(allowed = allowed, reason = raw?.reason?.trim()?.ifBlank { null })
    }

    private data class RawModeration(val allowed: Boolean?, val reason: String?)

    companion object {
        const val MAX_TEXT_CHARS = 3000
        private const val TAG = "ContentModeration"
        private val SAFETY_CATEGORIES = listOf(
            "HARM_CATEGORY_HARASSMENT",
            "HARM_CATEGORY_HATE_SPEECH",
            "HARM_CATEGORY_SEXUALLY_EXPLICIT",
            "HARM_CATEGORY_DANGEROUS_CONTENT"
        )
        private val BLOCKED_REASONS = setOf("SAFETY", "PROHIBITED_CONTENT", "BLOCKLIST", "SPII")
    }
}
