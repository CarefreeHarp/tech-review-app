package com.example.devicersapp.data.ai

import com.example.devicersapp.ui.models.ReviewInfo
import com.google.gson.Gson
import com.google.gson.JsonParseException
import com.google.gson.annotations.SerializedName
import javax.inject.Inject
import javax.inject.Named
import kotlinx.coroutines.CancellationException

/**
 * Mensaje del chat de un producto.
 *
 * @param fromUser Indica si lo escribió la persona o es la respuesta de la IA.
 * @param citedReviewIds Reseñas en las que se basó la respuesta; siempre existen en el producto.
 * @param showStores Indica si la respuesta debe mostrar los botones de las tiendas.
 */
data class ProductChatMessage(
    val fromUser: Boolean,
    val text: String,
    val citedReviewIds: List<Int> = emptyList(),
    val showStores: Boolean = false
)

/**
 * Chat que responde preguntas sobre un producto usando solo sus reseñas.
 *
 * Igual que el resumen, solo envía la calificación, el título y el texto de cada reseña, nunca datos
 * del autor. Cada reseña va con su ID para que Gemini indique en cuáles se basó; la app descarta los
 * IDs que no existan. Gemini nunca escribe enlaces: solo indica si hay que mostrar las tiendas, y la
 * app pone los botones con los enlaces guardados en Firestore.
 */
class ProductChatRepository @Inject constructor(
    private val service: GeminiService,
    @param:Named(ReviewSummaryRepository.GEMINI_API_KEY) private val apiKey: String
) {
    /** Espera antes de reintentar cuando Gemini está saturado; las pruebas la ponen en cero. */
    internal var retryDelayMillis: Long = 1_000

    /** Indica si hay clave configurada; sin ella la app no ofrece el chat. */
    val isAvailable: Boolean get() = apiKey.isNotBlank()

    /**
     * Responde [question] con las reseñas del producto y los mensajes anteriores del chat.
     *
     * @param hasStores Indica si el producto tiene tiendas registradas.
     */
    suspend fun ask(
        productName: String,
        reviews: List<ReviewInfo>,
        history: List<ProductChatMessage>,
        question: String,
        hasStores: Boolean
    ): Result<ProductChatMessage> = try {
        require(isAvailable) { "No hay una clave de Gemini configurada." }
        require(question.isNotBlank()) { "La pregunta está vacía." }
        val request = GeminiRequest(
            contents = listOf(
                GeminiContent(
                    parts = listOf(
                        GeminiPart(text = buildPrompt(productName, reviews, history, question, hasStores))
                    )
                )
            )
        )
        val text = service.generateWithFallback(ReviewSummaryRepository.MODEL, apiKey, request, retryDelayMillis)
            .candidates?.firstOrNull()?.content?.parts?.firstOrNull()?.text
        Result.success(
            parse(
                checkNotNull(text) { "Gemini no devolvió texto." },
                validReviewIds = reviews.take(MAX_REVIEWS).map { it.id }.toSet(),
                hasStores = hasStores
            )
        )
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        Result.failure(e)
    }

    /** Arma la instrucción en español con un número acotado de reseñas y de mensajes anteriores. */
    internal fun buildPrompt(
        productName: String,
        reviews: List<ReviewInfo>,
        history: List<ProductChatMessage>,
        question: String,
        hasStores: Boolean
    ): String = buildString {
        appendLine("Eres el asistente de Devicers, una app en español de reseñas de productos tecnológicos.")
        appendLine("Respondes preguntas sobre \"$productName\" usando ÚNICAMENTE las reseñas de abajo.")
        appendLine("Reglas:")
        appendLine("- No inventes datos. Si ninguna reseña habla del tema, dilo con honestidad.")
        appendLine("- Cuando las opiniones estén divididas, di cuántas reseñas opinan cada cosa.")
        appendLine("- Responde en 1 a 3 frases, en tono cercano.")
        appendLine("- Nunca escribas enlaces, direcciones web ni precios; no los conoces.")
        appendLine("- Si la pregunta no tiene que ver con el producto, explica que solo respondes sobre él.")
        if (hasStores) {
            appendLine("- Si la persona quiere comprarlo, saber dónde conseguirlo o su precio, pon show_stores en true y dile que abajo están las tiendas.")
        } else {
            appendLine("- Si la persona quiere comprarlo, dile que todavía no hay tiendas registradas para este producto; show_stores siempre es false.")
        }
        appendLine("Responde únicamente con un JSON con esta forma exacta:")
        appendLine("""{"answer": "tu respuesta", "review_ids": [IDs de las reseñas en las que te basaste], "show_stores": false}""")
        appendLine()
        appendLine("Reseñas:")
        if (reviews.isEmpty()) appendLine("(El producto aún no tiene reseñas.)")
        // Se limita el volumen enviado y se excluyen los datos de identidad del autor.
        reviews.take(MAX_REVIEWS).forEach { review ->
            val title = review.title
                ?.takeIf { it.isNotBlank() }
                ?.let { " – $it" }
                .orEmpty()
            appendLine("[ID ${review.id}] (${review.rating}/5)$title: ${review.body.take(MAX_BODY_CHARS)}")
        }
        val previous = history.takeLast(MAX_HISTORY)
        if (previous.isNotEmpty()) {
            appendLine()
            appendLine("Conversación anterior:")
            previous.forEach { message ->
                appendLine("${if (message.fromUser) "Persona" else "Asistente"}: ${message.text}")
            }
        }
        appendLine()
        appendLine("Pregunta de la persona: ${question.trim().take(MAX_QUESTION_LENGTH)}")
    }

    /**
     * Convierte el JSON de Gemini en el mensaje del chat. Descarta reseñas citadas que no existen,
     * quita cualquier enlace que se haya colado en el texto y solo muestra tiendas si el producto tiene.
     */
    internal fun parse(
        text: String,
        validReviewIds: Set<Int>,
        hasStores: Boolean
    ): ProductChatMessage {
        val json = text.trim()
            .removePrefix("```json")
            .removePrefix("```")
            .removeSuffix("```")
            .trim()
        val raw = try {
            Gson().fromJson(json, RawAnswer::class.java)
        } catch (e: JsonParseException) {
            throw IllegalStateException("La respuesta de Gemini no es un JSON válido.", e)
        }
        val answer = raw?.answer.orEmpty()
            .replace(LINK_PATTERN, "")
            .replace(Regex(" {2,}"), " ")
            .trim()
        check(answer.isNotBlank()) { "La respuesta de Gemini no trae texto." }
        return ProductChatMessage(
            fromUser = false,
            text = answer,
            citedReviewIds = raw.reviewIds.orEmpty().filter { it in validReviewIds }.distinct().take(MAX_CITATIONS),
            showStores = hasStores && raw.showStores == true
        )
    }

    /** Representa la respuesta antes de validar sus campos. */
    private data class RawAnswer(
        val answer: String?,
        @SerializedName("review_ids") val reviewIds: List<Int>?,
        @SerializedName("show_stores") val showStores: Boolean?
    )

    companion object {
        const val MAX_REVIEWS = 40
        const val MAX_BODY_CHARS = 600
        const val MAX_HISTORY = 6
        const val MAX_QUESTION_LENGTH = 200
        const val MAX_CITATIONS = 4
        private val LINK_PATTERN = Regex("""(https?://\S+|www\.\S+)""", RegexOption.IGNORE_CASE)
    }
}
