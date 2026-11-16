package com.example.devicersapp.data.datasource.implementations.firestore

import com.example.devicersapp.data.datasource.*
import com.example.devicersapp.ui.models.*
import com.example.devicersapp.data.dto.ResponseDTO.firestore.*
import com.example.devicersapp.data.dto.ResponseDTO.shared.*
import com.example.devicersapp.data.dto.RequestDTO.firestore.*
import com.google.firebase.firestore.*
import kotlinx.coroutines.tasks.await
import javax.inject.Inject

/** Implementa las operaciones de comentarios con las rutas y campos de Firestore v9. */
class CommentRemoteDataSourceFirestoreImplementation @Inject constructor(
    private val firestore: FirebaseFirestore
) : CommentRemoteDataSource {
    private val sequence get() = firestore.collection("counters").document("next_id")

    override suspend fun getComments(reviewId: Int?): List<CommentInfo> {
        val reviews = if (reviewId != null) listOf(firestore.collection("reviews").document(reviewId.toString()))
        else firestore.collection("reviews").get(Source.SERVER).await().documents.map { it.reference }
        return reviews.flatMap { review ->
            review.collection("comments").get(Source.SERVER).await().documents.map {
                it.toCommentFirestoreDto().toCommentInfo(review.id.toInt())
            }
        }
    }

    /**
     * Publica el comentario dentro de una transacción: el documento en reviews/{reviewId}/comments, el
     * contador comments_count de la reseña, las notificaciones (al autor de la reseña y, en una respuesta,
     * al autor del comentario respondido) y las secuencias de IDs se guardan juntos, o no se aplica ninguno.
     * Nadie recibe notificación por sus propios comentarios.
     */
    override suspend fun createComment(draft: CommentDraft): CommentInfo {
        require(draft.reviewId > 0 && draft.userId > 0 && draft.body.isNotBlank())
        draft.parentCommentId?.let { require(it > 0) }
        val reviewRef = firestore.collection("reviews").document(draft.reviewId.toString())
        val comments = reviewRef.collection("comments")
        val notifications = firestore.collection("notifications")
        val authorRef = firestore.collection("users").document(draft.userId.toString())
        val firstCommentId = commentIdSeed()
        val firstNotificationId = notificationIdSeed()
        val id = firestore.runTransaction { transaction ->
            // Firestore exige completar todas las lecturas de la transacción antes de la primera escritura.
            val review = transaction.get(reviewRef)
            check(review.exists() && review.getBoolean("is_active") == true) { "La reseña ya no está disponible." }
            val author = transaction.get(authorRef)
            check(author.exists()) { "No existe el perfil del autor del comentario." }
            val parentAuthorId = draft.parentCommentId?.let { parentId ->
                val parent = transaction.get(comments.document(parentId.toString()))
                check(parent.exists() && parent.getBoolean("is_active") == true) { "No existe el comentario al que responde." }
                parent.getLong("user_id")?.toInt()
            }
            val counters = transaction.get(sequence)
            var nextCommentId = counters.getLong("next_comment_id")?.toInt() ?: firstCommentId
            check(nextCommentId > 0)
            while (transaction.get(comments.document(nextCommentId.toString())).exists()) {
                check(nextCommentId < Int.MAX_VALUE) { "Se agotaron los IDs de comentario." }
                nextCommentId++
            }
            // Destinatarios: quien recibe la respuesta y el autor de la reseña. Nadie se notifica a sí mismo,
            // y si el autor de la reseña es también el del comentario respondido, recibe solo la respuesta.
            val reviewAuthorId = review.getLong("user_id")?.toInt()
            val pendingNotifications = buildList {
                if (parentAuthorId != null && parentAuthorId != draft.userId) {
                    add(parentAuthorId to NotificationTypes.COMMENT_REPLY)
                }
                if (reviewAuthorId != null && reviewAuthorId != draft.userId && reviewAuthorId != parentAuthorId) {
                    add(reviewAuthorId to NotificationTypes.COMMENT)
                }
            }
            // Cada aviso toma el siguiente ID libre de la secuencia, sin repetir el del aviso anterior.
            var nextNotificationId = counters.getLong("next_notification_id")?.toInt() ?: firstNotificationId
            check(nextNotificationId > 0)
            val notificationsToWrite = pendingNotifications.map { (recipientId, type) ->
                while (transaction.get(notifications.document(nextNotificationId.toString())).exists()) {
                    check(nextNotificationId < Int.MAX_VALUE) { "Se agotaron los IDs de notificación." }
                    nextNotificationId++
                }
                val notification = CreateNotificationFirestoreDto(
                    user_id = recipientId,
                    actor_user_id = draft.userId,
                    type = type,
                    review_id = draft.reviewId,
                    comment_id = nextCommentId
                )
                (nextNotificationId++ to notification)
            }
            // Copia el nombre y la foto del autor; la Cloud Function syncUserInfoInComments los mantiene al día.
            val comment = draft.toCreateCommentFirestoreDto(
                username = checkNotNull(author.getString("username")) { "El autor no tiene nombre de usuario." },
                profileImageUrl = author.getString("profile_image_url")
            )
            transaction.set(comments.document(nextCommentId.toString()), comment.fields(nextCommentId))
            transaction.update(reviewRef, "comments_count", FieldValue.increment(1))
            // merge conserva las demás secuencias (usuarios, reseñas...) guardadas en este mismo documento.
            val nextIds = buildMap {
                put("next_comment_id", nextCommentId.toLong() + 1)
                if (notificationsToWrite.isNotEmpty()) put("next_notification_id", nextNotificationId.toLong())
            }
            transaction.set(sequence, nextIds, SetOptions.merge())
            notificationsToWrite.forEach { (notificationId, notification) ->
                transaction.set(
                    notifications.document(notificationId.toString()),
                    notification.fields(notificationId)
                )
            }
            nextCommentId
        }.await()
        // La lectura posterior trae las fechas que asignó el servidor.
        return comments.document(id.toString()).get(Source.SERVER).await()
            .toCommentFirestoreDto().toCommentInfo(draft.reviewId)
    }

    /**
     * Retira el comentario sin borrar el documento: sus respuestas siguen colgando de él y el hilo lo
     * muestra como "Comentario eliminado". En la misma transacción descuenta comments_count y borra las
     * notificaciones que apuntan a este comentario (el aviso de comentario o respuesta y sus likes).
     */
    override suspend fun deleteComment(
        reviewId: Int,
        commentId: Int,
        userId: Int
    ) {
        require(reviewId > 0 && commentId > 0 && userId > 0)
        val reviewRef = firestore.collection("reviews").document(reviewId.toString())
        val commentRef = reviewRef.collection("comments").document(commentId.toString())
        // El SDK de Android no consulta dentro de transacciones: los avisos se buscan antes y se borran dentro.
        val relatedNotifications = firestore.collection("notifications")
            .whereEqualTo("comment_id", commentId).get(Source.SERVER).await().documents
            .filter { it.getLong("review_id") == reviewId.toLong() }
            .map { it.reference }
        firestore.runTransaction { transaction ->
            val comment = transaction.get(commentRef)
            check(comment.exists() && comment.getBoolean("is_active") == true) { "El comentario ya no está disponible." }
            check(comment.integer("user_id") == userId) { "Solo el autor puede eliminar su comentario." }
            val review = transaction.get(reviewRef)
            transaction.update(
                commentRef,
                mapOf(
                    "is_active" to false,
                    "updated_at" to FieldValue.serverTimestamp()
                )
            )
            if (review.exists()) {
                val commentsCount = ((review.getLong("comments_count") ?: 0L) - 1).coerceAtLeast(0)
                transaction.update(reviewRef, "comments_count", commentsCount)
            }
            relatedNotifications.forEach { transaction.delete(it) }
        }.await()
    }

    /** Primer ID disponible cuando counters/next_id aún no tiene la secuencia de comentarios. */
    private suspend fun commentIdSeed(): Int {
        sequence.get(Source.SERVER).await().getLong("next_comment_id")?.let { return it.toInt() }
        // Los comentarios viven en subcolecciones: la consulta de grupo revisa los de todas las reseñas.
        val existingIds = firestore.collectionGroup("comments").get(Source.SERVER).await().documents
            .mapNotNull { it.getLong("id")?.toInt() }
        return (existingIds.maxOrNull() ?: 0) + 1
    }

    /** Primer ID disponible cuando counters/next_id aún no tiene la secuencia de notificaciones. */
    private suspend fun notificationIdSeed(): Int {
        sequence.get(Source.SERVER).await().getLong("next_notification_id")?.let { return it.toInt() }
        return (firestore.collection("notifications").orderBy("id", Query.Direction.DESCENDING).limit(1)
            .get(Source.SERVER).await().documents.firstOrNull()?.integer("id") ?: 0) + 1
    }
}
