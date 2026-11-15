package com.example.devicersapp.ui.models

/**
 * Nivel de confiabilidad con el que se resume un puntaje de 0 a 100. Los límites los define la
 * Cloud Function según config/reliability; la app solo muestra el nivel que llega guardado.
 */
enum class ReliabilityLevel {
    HIGH,
    MEDIUM,
    LOW;

    companion object {
        /** Traduce el texto guardado en Firestore ("alta", "media" o "baja"); otro valor se toma como baja. */
        fun fromStored(value: String?): ReliabilityLevel = when (value) {
            "alta" -> HIGH
            "media" -> MEDIUM
            else -> LOW
        }
    }
}

/**
 * Confiabilidad de un usuario calculada por la Cloud Function con sus reseñas pasadas.
 * Cada factor va de 0 a 100.
 *
 * @param score Puntaje total ponderado.
 * @param level Nivel que resume el puntaje.
 * @param recency Qué tan reciente es su última reseña.
 * @param seniority Qué tan antiguo es el usuario en la app.
 * @param approval Qué tan bien calificadas están sus reseñas según likes y dislikes.
 */
data class UserReliabilityInfo(
    val score: Int,
    val level: ReliabilityLevel,
    val recency: Int,
    val seniority: Int,
    val approval: Int
)

/**
 * Confiabilidad de una reseña: su propia aprobación combinada con la recencia y la antigüedad
 * de su autor.
 *
 * @param score Puntaje de 0 a 100.
 * @param level Nivel que resume el puntaje.
 */
data class ReviewReliabilityInfo(
    val score: Int,
    val level: ReliabilityLevel
)

/**
 * Estado confirmado por la fuente después de dar o quitar un dislike a una reseña.
 *
 * @param isDisliked Indica si el usuario quedó con dislike sobre la reseña.
 * @param dislikes Cantidad de dislikes de la reseña después de la operación.
 */
data class ReviewDislikeStatus(
    val isDisliked: Boolean,
    val dislikes: Int
)

/** Texto que muestra la app para cada nivel. */
fun ReliabilityLevel.labelResId(): Int = when (this) {
    ReliabilityLevel.HIGH -> com.example.devicersapp.R.string.reliability_level_high
    ReliabilityLevel.MEDIUM -> com.example.devicersapp.R.string.reliability_level_medium
    ReliabilityLevel.LOW -> com.example.devicersapp.R.string.reliability_level_low
}
