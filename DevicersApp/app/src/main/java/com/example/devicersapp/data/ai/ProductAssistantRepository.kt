package com.example.devicersapp.data.ai

import com.example.devicersapp.ui.models.ProductInfo
import com.google.gson.Gson
import com.google.gson.JsonParseException
import com.google.gson.annotations.SerializedName
import javax.inject.Inject
import javax.inject.Named
import kotlinx.coroutines.CancellationException

/**
 * Mensaje del asistente de productos.
 *
 * @param fromUser Indica si lo escribió la persona o es la respuesta de la IA.
 * @param imageUri Foto que adjuntó la persona, solo para mostrarla en su mensaje.
 * @param productIds Productos del catálogo que recomienda la IA; siempre existen en el catálogo.
 */
data class AssistantMessage(
    val fromUser: Boolean,
    val text: String,
    val imageUri: String? = null,
    val productIds: List<Int> = emptyList()
)

/** Foto lista para enviar a Gemini. */
data class AssistantImage(
    val mimeType: String,
    val base64: String
)

/**
 * Asistente que encuentra productos del catálogo a partir de una pregunta, una foto o ambas.
 *
 * Gemini recibe la foto y una lista del catálogo con el ID, el nombre, el modelo, la marca y la
 * categoría de cada producto, y responde solo con IDs de esa lista. La app descarta los IDs que no
 * existan y arma las tarjetas con los datos reales de Firestore, así la IA nunca inventa productos.
 */
class ProductAssistantRepository @Inject constructor(
    private val service: GeminiService,
    @param:Named(ReviewSummaryRepository.GEMINI_API_KEY) private val apiKey: String
) {
    /** Espera antes de reintentar cuando Gemini está saturado; las pruebas la ponen en cero. */
    internal var retryDelayMillis: Long = 1_000

    /** Indica si hay clave configurada; sin ella la app no ofrece el asistente. */
    val isAvailable: Boolean get() = apiKey.isNotBlank()

    /** Responde [question] y, si se adjunta, analiza [image] para buscar productos parecidos. */
    suspend fun ask(
        catalog: List<ProductInfo>,
        history: List<AssistantMessage>,
        question: String,
        image: AssistantImage?
    ): Result<AssistantMessage> = try {
        require(isAvailable) { "No hay una clave de Gemini configurada." }
        require(question.isNotBlank() || image != null) { "No hay pregunta ni foto." }
        val parts = buildList {
            add(GeminiPart(text = buildPrompt(catalog, history, question, image != null)))
            image?.let { add(GeminiPart(inlineData = GeminiInlineData(it.mimeType, it.base64))) }
        }
        val request = GeminiRequest(contents = listOf(GeminiContent(parts = parts)))
        val text = service.generateWithFallback(ReviewSummaryRepository.MODEL, apiKey, request, retryDelayMillis)
            .candidates?.firstOrNull()?.content?.parts?.firstNotNullOfOrNull { it.text }
        Result.success(
            parse(
                checkNotNull(text) { "Gemini no devolvió texto." },
                validProductIds = catalog.take(MAX_PRODUCTS).map { it.id }.toSet()
            )
        )
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        Result.failure(e)
    }

    /** Arma la instrucción en español con el catálogo y los últimos mensajes del chat. */
    internal fun buildPrompt(
        catalog: List<ProductInfo>,
        history: List<AssistantMessage>,
        question: String,
        hasImage: Boolean
    ): String = buildString {
        appendLine("Eres el asistente de Devicers, una app en español de reseñas de productos tecnológicos.")
        appendLine("Ayudas a encontrar productos del catálogo de abajo y respondes preguntas sobre ellos.")
        appendLine("Reglas:")
        appendLine("- Recomienda SOLO productos del catálogo, usando sus IDs. Nunca inventes productos.")
        appendLine("- Si hay una foto, describe brevemente qué dispositivo crees que es y busca en el catálogo ese producto o los más parecidos (misma marca, tipo o categoría).")
        appendLine("- Si el producto exacto no está en el catálogo, dilo con honestidad y recomienda los más parecidos.")
        appendLine("- Si la foto no muestra un dispositivo tecnológico, dilo y no recomiendes nada.")
        appendLine("- Ordena los IDs del más al menos parecido; máximo $MAX_RESULTS.")
        appendLine("- Responde en 1 a 3 frases, en tono cercano. Nunca escribas enlaces ni precios.")
        appendLine("Responde únicamente con un JSON con esta forma exacta:")
        appendLine("""{"answer": "tu respuesta", "product_ids": [IDs del catálogo]}""")
        appendLine()
        appendLine("Catálogo:")
        catalog.take(MAX_PRODUCTS).forEach { product ->
            val details = listOfNotNull(
                product.model?.takeIf { it.isNotBlank() },
                product.brandName.takeIf { it.isNotBlank() }?.let { "marca $it" },
                product.categoryName.takeIf { it.isNotBlank() }?.let { "categoría $it" }
            ).joinToString(", ")
            val rating = product.reviews.filter { it.isActive }.takeIf { it.isNotEmpty() }
                ?.let { reviews -> " (%.1f/5 en %d reseñas)".format(reviews.map { it.rating }.average(), reviews.size) }
                .orEmpty()
            appendLine("[ID ${product.id}] ${product.name}${if (details.isNotEmpty()) " – $details" else ""}$rating")
        }
        val previous = history.takeLast(MAX_HISTORY)
        if (previous.isNotEmpty()) {
            appendLine()
            appendLine("Conversación anterior:")
            previous.forEach { message ->
                val products = message.productIds.takeIf { it.isNotEmpty() }?.let { " [productos: ${it.joinToString()}]" }.orEmpty()
                appendLine("${if (message.fromUser) "Persona" else "Asistente"}: ${message.text}$products")
            }
        }
        appendLine()
        if (hasImage) appendLine("La persona adjuntó la foto que va con este mensaje.")
        appendLine("Mensaje de la persona: ${question.trim().take(MAX_QUESTION_LENGTH).ifBlank { "¿Qué producto es este?" }}")
    }

    /** Convierte el JSON de Gemini en el mensaje; descarta IDs que no existan y quita enlaces. */
    internal fun parse(
        text: String,
        validProductIds: Set<Int>
    ): AssistantMessage {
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
        return AssistantMessage(
            fromUser = false,
            text = answer,
            productIds = raw.productIds.orEmpty().filter { it in validProductIds }.distinct().take(MAX_RESULTS)
        )
    }

    /** Representa la respuesta antes de validar sus campos. */
    private data class RawAnswer(
        val answer: String?,
        @SerializedName("product_ids") val productIds: List<Int>?
    )

    companion object {
        const val MAX_PRODUCTS = 300
        const val MAX_RESULTS = 4
        const val MAX_HISTORY = 6
        const val MAX_QUESTION_LENGTH = 300
        private val LINK_PATTERN = Regex("""(https?://\S+|www\.\S+)""", RegexOption.IGNORE_CASE)
    }
}
