package com.example.devicersapp.data.ai

import com.example.devicersapp.ui.models.ReviewInfo
import com.google.gson.Gson
import com.google.gson.JsonParseException
import javax.inject.Inject
import javax.inject.Named
import kotlinx.coroutines.CancellationException

/** Resumen generado a partir de las reseñas de un producto. */
data class ReviewSummary(
    val summary: String,
    val pros: List<String>,
    val cons: List<String>
)

/**
 * Resume con Gemini todas las reseñas visibles de un producto.
 *
 * Solo envía la calificación, el título y el texto de cada reseña: nunca nombres ni datos del autor.
 * No guarda nada; cada llamada genera un resumen nuevo a partir de las reseñas recibidas.
 */
class ReviewSummaryRepository @Inject constructor(
    private val service: GeminiService,
    @param:Named(GEMINI_API_KEY) private val apiKey: String
) {
    /** Indica si hay clave configurada; sin ella la app no ofrece el resumen. */
    val isAvailable: Boolean get() = apiKey.isNotBlank()

    /** Envía las reseñas recibidas y transforma la respuesta o devuelve el error sin ocultarlo. */
    suspend fun summarize(
        productName: String,
        reviews: List<ReviewInfo>
    ): Result<ReviewSummary> = try {
        require(isAvailable) { "No hay una clave de Gemini configurada." }
        require(reviews.isNotEmpty()) { "No hay reseñas para resumir." }
        val request = GeminiRequest(
            contents = listOf(
                GeminiContent(
                    parts = listOf(
                        GeminiPart(text = buildPrompt(productName, reviews))
                    )
                )
            )
        )
        val text = service.generateContent(
            model = MODEL,
            apiKey = apiKey,
            request = request
        )
            .candidates?.firstOrNull()?.content?.parts?.firstOrNull()?.text
        Result.success(parse(checkNotNull(text) { "Gemini no devolvió texto." }))
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        Result.failure(e)
    }

    /** Arma la instrucción en español con un número acotado de reseñas para no exceder los tokens. */
    internal fun buildPrompt(
        productName: String,
        reviews: List<ReviewInfo>
    ): String = buildString {
        appendLine("Eres un asistente que resume reseñas de productos tecnológicos para una app en español.")
        appendLine("Resume las opiniones de los usuarios sobre \"$productName\".")
        appendLine("Responde únicamente con un JSON con esta forma exacta:")
        appendLine("""{"summary": "2 o 3 frases", "pros": ["máximo 3 puntos"], "cons": ["máximo 3 puntos"]}""")
        appendLine("Usa solo lo que dicen las reseñas; no inventes datos. Si no hay puntos en contra, deja la lista vacía.")
        appendLine()
        appendLine("Reseñas:")
        // Se limita el volumen enviado y se excluyen los datos de identidad del autor.
        reviews.take(MAX_REVIEWS).forEachIndexed { index, review ->
            val title = review.title
                ?.takeIf { it.isNotBlank() }
                ?.let { " – $it" }
                .orEmpty()
            appendLine("${index + 1}. (${review.rating}/5)$title: ${review.body.take(MAX_BODY_CHARS)}")
        }
    }

    /** Convierte el JSON de Gemini en el modelo; tolera bloques ```json alrededor de la respuesta. */
    internal fun parse(text: String): ReviewSummary {
        val json = text.trim()
            .removePrefix("```json")
            .removePrefix("```")
            .removeSuffix("```")
            .trim()
        val raw = try {
            Gson().fromJson(json, RawSummary::class.java)
        } catch (e: JsonParseException) {
            throw IllegalStateException("La respuesta de Gemini no es un JSON válido.", e)
        }
        // Se exige texto principal; las listas opcionales se limpian y limitan antes de mostrarlas.
        val summary = raw?.summary?.trim().orEmpty()
        check(summary.isNotBlank()) { "La respuesta de Gemini no trae resumen." }
        return ReviewSummary(
            summary = summary,
            pros = raw.pros.orEmpty().map { it.trim() }.filter { it.isNotBlank() }.take(3),
            cons = raw.cons.orEmpty().map { it.trim() }.filter { it.isNotBlank() }.take(3)
        )
    }

    /** Representa la respuesta antes de validar sus campos opcionales. */
    private data class RawSummary(
        val summary: String?,
        val pros: List<String>?,
        val cons: List<String>?
    )

    companion object {
        const val GEMINI_API_KEY = "gemini_api_key"
        const val MODEL = "gemini-3.1-flash-lite"
        const val MAX_REVIEWS = 40
        const val MAX_BODY_CHARS = 600
    }
}
