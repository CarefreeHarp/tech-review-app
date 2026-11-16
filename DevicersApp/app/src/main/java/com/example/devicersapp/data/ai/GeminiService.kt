package com.example.devicersapp.data.ai

import retrofit2.http.Body
import retrofit2.http.Header
import retrofit2.http.POST
import retrofit2.http.Path

/** Define la petición de Retrofit a Gemini; la clave se envía en un encabezado HTTP. */
interface GeminiService {
    @POST("v1beta/models/{model}:generateContent")
    suspend fun generateContent(
        @Path("model") model: String,
        @Header("x-goog-api-key") apiKey: String,
        @Body request: GeminiRequest
    ): GeminiResponse
}

/** Contiene la instrucción y las opciones de generación enviadas a Gemini. */
data class GeminiRequest(
    val contents: List<GeminiContent>,
    val generationConfig: GeminiGenerationConfig = GeminiGenerationConfig(),
    // Solo el moderador la envía; los nulos no se incluyen en el JSON de la petición.
    val safetySettings: List<GeminiSafetySetting>? = null
)

/** Ajusta qué tan estricto es Gemini con una categoría de contenido sensible. */
data class GeminiSafetySetting(val category: String, val threshold: String)

/** Agrupa las partes de texto de un mensaje para la API. */
data class GeminiContent(val parts: List<GeminiPart>)

/**
 * Representa una parte de una petición o respuesta: un texto o, solo en el asistente, una imagen.
 * Los nulos no se incluyen en el JSON, así que las peticiones de solo texto no cambian.
 */
data class GeminiPart(
    val text: String? = null,
    val inlineData: GeminiInlineData? = null
)

/** Imagen enviada dentro de la petición, codificada en Base64. */
data class GeminiInlineData(
    val mimeType: String,
    val data: String
)

/** Solicita una respuesta JSON y define los límites de generación del modelo. */
data class GeminiGenerationConfig(
    val responseMimeType: String = "application/json",
    val temperature: Double = 0.3,
    // El razonamiento del modelo también consume tokens; el margen evita respuestas truncadas.
    val maxOutputTokens: Int = 4096
)

/** Contiene los candidatos devueltos por Gemini; se utiliza el primero. */
data class GeminiResponse(
    val candidates: List<GeminiCandidate>? = null,
    val promptFeedback: GeminiPromptFeedback? = null
)

/** Indica si Gemini bloqueó la instrucción completa por sus filtros de seguridad. */
data class GeminiPromptFeedback(val blockReason: String? = null)

/** Contiene el mensaje de un candidato de la respuesta. */
data class GeminiCandidate(
    val content: GeminiContent? = null,
    val finishReason: String? = null
)
