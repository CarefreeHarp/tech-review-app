package com.example.devicersapp.data.datasource.implementations.firestore

import com.example.devicersapp.data.datasource.ReviewDislikeRemoteDataSource
import com.example.devicersapp.data.dto.RequestDTO.firestore.CreateNotificationFirestoreDto
import com.example.devicersapp.data.dto.RequestDTO.firestore.CreateReviewDislikeFirestoreDto
import com.example.devicersapp.data.dto.ResponseDTO.firestore.integer
import com.example.devicersapp.ui.models.NotificationTypes
import com.example.devicersapp.ui.models.ReviewDislikeStatus
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.Query
import com.google.firebase.firestore.SetOptions
import com.google.firebase.firestore.Source
import javax.inject.Inject
import kotlinx.coroutines.tasks.await

/**
 * Implementa los dislikes de reseñas con la misma estructura que los likes: el documento en
 * reviews/{reviewId}/dislikes/{userId}, el contador dislikes_count y la notificación del autor.
 */
class ReviewDislikeRemoteDataSourceFirestoreImplementation @Inject constructor(
    private val firestore: FirebaseFirestore
) : ReviewDislikeRemoteDataSource {
    private val reviews get() = firestore.collection("reviews")
    private val notifications get() = firestore.collection("notifications")
    private val sequence get() = firestore.collection("counters").document("next_id")

    /** El documento del dislike usa el ID del usuario, así que basta comprobar si existe. */
    override suspend fun getDislikeStatus(reviewId: Int, userId: Int): ReviewDislikeStatus {
        require(reviewId > 0 && userId > 0)
        val reviewRef = reviews.document(reviewId.toString())
        val review = reviewRef.get(Source.SERVER).await()
        val dislike = reviewRef.collection("dislikes").document(userId.toString()).get(Source.SERVER).await()
        return ReviewDislikeStatus(
            isDisliked = dislike.exists(),
            dislikes = (review.getLong("dislikes_count") ?: 0L).toInt()
        )
    }

    /**
     * Alterna el dislike dentro de una transacción: el documento en dislikes, el contador
     * dislikes_count de la reseña y la notificación del autor se crean o se eliminan juntos.
     */
    override suspend fun sendReviewDislike(
        reviewId: Int,
        userId: Int
    ): ReviewDislikeStatus {
        require(reviewId > 0 && userId > 0)
        val reviewRef = reviews.document(reviewId.toString())
        val dislikeRef = reviewRef.collection("dislikes").document(userId.toString())
        // El SDK cliente no admite consultas dentro de una transacción; las notificaciones previas
        // de este mismo dislike se localizan antes para eliminarlas junto con el documento.
        val previousNotifications = notifications.whereEqualTo(
            "review_id",
            reviewId
        ).get(Source.SERVER).await()
            .documents.filter {
                it.getString("type") == NotificationTypes.REVIEW_DISLIKE && it.getLong("actor_user_id") == userId.toLong()
            }.map { it.reference }
        val firstNotificationId = notificationIdSeed()
        return firestore.runTransaction { transaction ->
            // Firestore exige completar todas las lecturas de la transacción antes de la primera escritura.
            val review = transaction.get(reviewRef)
            check(review.exists()) { "No existe la reseña." }
            val authorId = review.getLong("user_id")?.toInt()
            val dislikes = (review.getLong("dislikes_count") ?: 0L).toInt()
            val wasDisliked = transaction.get(dislikeRef).exists()
            val superlike = transaction.get(
                reviewRef.collection("superlikes").document(userId.toString())
            )
            check(wasDisliked || !superlike.exists()) { "Ya diste un super like a esta reseña." }
            // El autor no recibe notificaciones por los dislikes que da a sus propias reseñas.
            val notificationId = if (!wasDisliked && authorId != null && authorId != userId) {
                var nextNotificationId =
                    transaction.get(sequence).getLong("next_notification_id")?.toInt() ?: firstNotificationId
                check(nextNotificationId > 0)
                while (transaction.get(notifications.document(nextNotificationId.toString())).exists()) {
                    check(nextNotificationId < Int.MAX_VALUE) { "Se agotaron los IDs de notificación." }
                    nextNotificationId++
                }
                nextNotificationId
            } else null

            previousNotifications.forEach { transaction.delete(it) }
            if (wasDisliked) {
                transaction.delete(dislikeRef)
                transaction.update(
                    reviewRef,
                    "dislikes_count",
                    FieldValue.increment(-1)
                )
                ReviewDislikeStatus(
                    isDisliked = false,
                    dislikes = (dislikes - 1).coerceAtLeast(0)
                )
            } else {
                transaction.set(
                    dislikeRef,
                    CreateReviewDislikeFirestoreDto(userId).fields()
                )
                transaction.update(
                    reviewRef,
                    "dislikes_count",
                    FieldValue.increment(1)
                )
                notificationId?.let { id ->
                    val notification = CreateNotificationFirestoreDto(
                        user_id = requireNotNull(authorId),
                        actor_user_id = userId,
                        type = NotificationTypes.REVIEW_DISLIKE,
                        review_id = reviewId,
                        comment_id = null
                    )
                    transaction.set(
                        notifications.document(id.toString()),
                        notification.fields(id)
                    )
                    // merge conserva las secuencias de usuarios y reseñas en este mismo documento.
                    transaction.set(
                        sequence,
                        mapOf("next_notification_id" to id.toLong() + 1),
                        SetOptions.merge()
                    )
                }
                ReviewDislikeStatus(
                    isDisliked = true,
                    dislikes = dislikes + 1
                )
            }
        }.await()
    }

    /** Primer ID disponible cuando counters/next_id aún no tiene la secuencia de notificaciones. */
    private suspend fun notificationIdSeed(): Int {
        sequence.get(Source.SERVER).await().getLong("next_notification_id")?.let { return it.toInt() }
        // Continúa después del mayor ID existente para no sobrescribir notificaciones previas.
        val latestNotification = notifications.orderBy(
            "id",
            Query.Direction.DESCENDING
        ).limit(1).get(Source.SERVER).await()
            .documents.firstOrNull()
        return (latestNotification?.integer("id") ?: 0) + 1
    }
}
