package com.example.devicersapp.data.ai

import android.util.Log
import com.google.gson.Gson
import com.google.gson.JsonParseException
import javax.inject.Inject
import javax.inject.Named
import kotlinx.coroutines.CancellationException
import retrofit2.HttpException

/**
 * Campos de texto del formulario de una reseña, tal como los escribe la persona.
 *
 * @param title Título de la reseña.
 * @param experience Relato de la experiencia con el producto.
 * @param advantage Ventaja destacada; puede estar vacía.
 * @param disadvantage Desventaja destacada; puede estar vacía.
 */
data class ReviewText(
    val title: String,
    val experience: String,
    val advantage: String,
    val disadvantage: String
)

/**
 * Pide a Gemini que reescriba una reseña con redacción profesional, sin cambiar lo que opina
 * la persona. Reutiliza el mismo servicio y la misma clave del resumen de reseñas.
 */
class ReviewWritingRepository @Inject constructor(
    private val service: GeminiService,
    @param:Named(ReviewSummaryRepository.GEMINI_API_KEY) private val apiKey: String
) {
    /** Espera antes de reintentar cuando Gemini está saturado; las pruebas la ponen en cero. */
    internal var retryDelayMillis: Long = 1_000

    /** Indica si hay clave configurada; sin ella la app no ofrece el botón. */
    val isAvailable: Boolean get() = apiKey.isNotBlank()

    /** Devuelve la reseña reescrita; ante cualquier error responde con un fallo y no toca el texto. */
    suspend fun improve(text: ReviewText): Result<ReviewText> = try {
        require(isAvailable) { "No hay una clave de Gemini configurada." }
        require(text.experience.isNotBlank()) { "No hay experiencia para mejorar." }
        val request = GeminiRequest(listOf(GeminiContent(listOf(GeminiPart(buildPrompt(text))))))
        val answer = service.generateWithFallback(ReviewSummaryRepository.MODEL, apiKey, request, retryDelayMillis)
            .candidates?.firstOrNull()?.content?.parts?.firstOrNull()?.text
        Result.success(parse(checkNotNull(answer) { "Gemini no devolvió texto." }, text))
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        // Se deja en Logcat el motivo (por ejemplo, la respuesta HTTP de Gemini) para diagnosticarlo.
        // runCatching evita fallar en las pruebas unitarias, donde Log no está disponible.
        val detail = (e as? HttpException)?.response()?.errorBody()?.string()
        runCatching { Log.w(TAG, "No se pudo mejorar la redacción: ${e.message} ${detail.orEmpty()}", e) }
        Result.failure(e)
    }

    /** Arma la instrucción en español con los campos actuales del formulario. */
    internal fun buildPrompt(text: ReviewText): String = buildString {
        appendLine("Eres un editor de una app en español de reseñas de productos tecnológicos.")
        appendLine("Mejora la redacción de esta reseña para que suene profesional, clara y bien escrita.")
        appendLine("Reglas:")
        appendLine("- Conserva las opiniones, los datos y el tono de la persona, en primera persona.")
        appendLine("- No inventes características, cifras ni experiencias que no estén en el texto.")
        appendLine("- Corrige ortografía, puntuación y orden de las ideas.")
        appendLine("- Quita groserías o insultos sin cambiar la opinión.")
        appendLine("- Título de máximo $MAX_TITLE_CHARS caracteres y experiencia de máximo $MAX_EXPERIENCE_CHARS caracteres.")
        appendLine("- Ventaja y desventaja en una frase corta cada una; si están vacías, déjalas vacías.")
        appendLine("- Si el título está vacío, propón uno corto a partir de la experiencia.")
        appendLine("Responde únicamente con un JSON con esta forma exacta:")
        appendLine("""{"title": "...", "experience": "...", "advantage": "...", "disadvantage": "..."}""")
        appendLine()
        appendLine("Título: ${text.title.trim()}")
        appendLine("Experiencia: ${text.experience.trim()}")
        appendLine("Ventaja: ${text.advantage.trim()}")
        append("Desventaja: ${text.disadvantage.trim()}")
    }

    /**
     * Convierte la respuesta en los campos del formulario; tolera bloques ```json y respeta los
     * límites de la app aunque el modelo se pase.
     */
    internal fun parse(answer: String, original: ReviewText): ReviewText {
        // Toma solo el objeto JSON, aunque el modelo agregue texto o bloques ``` alrededor.
        val start = answer.indexOf('{')
        val end = answer.lastIndexOf('}')
        check(start >= 0 && end > start) { "La respuesta de Gemini no trae un JSON." }
        val json = answer.substring(start, end + 1)
        val raw = try {
            Gson().fromJson(json, RawReviewText::class.java)
        } catch (e: JsonParseException) {
            throw IllegalStateException("La respuesta de Gemini no es un JSON válido.", e)
        }
        val experience = raw?.experience?.trim().orEmpty()
        check(experience.isNotBlank()) { "La respuesta de Gemini no trae la experiencia." }
        return ReviewText(
            // Si la persona no puso título, se acepta el que proponga Gemini a partir de su texto.
            title = raw?.title?.trim()?.ifBlank { null }?.take(MAX_TITLE_CHARS) ?: original.title,
            experience = experience.take(MAX_EXPERIENCE_CHARS),
            // Un campo vacío en el original se mantiene vacío para no inventar ventajas o desventajas.
            advantage = if (original.advantage.isBlank()) "" else raw?.advantage?.trim().orEmpty(),
            disadvantage = if (original.disadvantage.isBlank()) "" else raw?.disadvantage?.trim().orEmpty()
        )
    }

    private data class RawReviewText(
        val title: String?,
        val experience: String?,
        val advantage: String?,
        val disadvantage: String?
    )

    companion object {
        const val MAX_TITLE_CHARS = 80
        const val MAX_EXPERIENCE_CHARS = 500
        private const val TAG = "ReviewWriting"
    }
}
