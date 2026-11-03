package com.example.devicersapp.data.ai

import retrofit2.http.Body
import retrofit2.http.Header
import retrofit2.http.POST
import retrofit2.http.Path

/** Endpoint generateContent de la API de Gemini; la clave viaja en el encabezado x-goog-api-key. */
interface GeminiService {
    @POST("v1beta/models/{model}:generateContent")
    suspend fun generateContent(
        @Path("model") model: String,
        @Header("x-goog-api-key") apiKey: String,
        @Body request: GeminiRequest
    ): GeminiResponse
}

/** Cuerpo de la petición: un único turno de texto y la configuración de salida. */
data class GeminiRequest(
    val contents: List<GeminiContent>,
    val generationConfig: GeminiGenerationConfig = GeminiGenerationConfig()
)

data class GeminiContent(val parts: List<GeminiPart>)

data class GeminiPart(val text: String)

/** Pide la respuesta como JSON para leer el resumen sin interpretar texto libre. */
data class GeminiGenerationConfig(
    val responseMimeType: String = "application/json",
    val temperature: Double = 0.3,
    // Holgado a propósito: el razonamiento interno del modelo también gasta tokens de salida y con poco margen
    // el JSON llega cortado.
    val maxOutputTokens: Int = 4096
)

/** Respuesta de Gemini; solo se usa el texto del primer candidato. */
data class GeminiResponse(val candidates: List<GeminiCandidate>? = null)

data class GeminiCandidate(val content: GeminiContent? = null)
