package com.example.devicersapp.data.repository

import com.example.devicersapp.data.datasource.*
import com.example.devicersapp.ui.models.*

import java.time.Instant

/** Arma los hilos y resuelve las fotos ausentes sin modificar la copia persistida del comentario. */
class CommentRepository(
    private val source: CommentRemoteDataSource,
    private val users: UserRemoteDataSource,
    private val likes: CommentLikeRemoteDataSource
) {
    suspend fun getComments(reviewId: Int? = null): List<CommentInfo> = source.getComments(reviewId)
    /** Publica el texto sin espacios sobrantes o entrega el fallo para conservar el borrador en pantalla. */
    suspend fun createComment(draft: CommentDraft): Result<CommentInfo> = repositoryResult {
        require(draft.body.isNotBlank()) { "El comentario no puede estar vacío." }
        source.createComment(draft.copy(body = draft.body.trim()))
    }
    /** Retira un comentario propio; el fallo se entrega para mostrarlo sin alterar el hilo. */
    suspend fun deleteComment(
        reviewId: Int,
        commentId: Int,
        userId: Int
    ): Result<Unit> = repositoryResult { source.deleteComment(reviewId, commentId, userId) }

    /**
     * Las respuestas huérfanas quedan en la raíz y los ciclos no repiten comentarios. Un comentario
     * retirado solo aparece, como marcador, si todavía cuelga de él alguna respuesta activa.
     */
    suspend fun getThread(
        reviewId: Int,
        currentUserId: Int? = null
    ): List<CommentThreadItem> {
        val likedIds = if (currentUserId == null) emptySet() else likes.getCommentLikes(reviewId)
            .filter { it.userId == currentUserId }.map { it.commentId }.toSet()
        val allComments = getComments(reviewId)
        val childrenByParentId = allComments.groupBy { it.parentCommentId }
        val keptIds = mutableSetOf<Int>()
        val inspectedIds = mutableSetOf<Int>()
        // Recorre de abajo hacia arriba: se conserva lo activo y todo retirado con descendencia conservada.
        fun keep(comment: CommentInfo): Boolean {
            if (!inspectedIds.add(comment.id)) return comment.id in keptIds
            val hasKeptChild = childrenByParentId[comment.id].orEmpty().map { keep(it) }.any { it }
            if (comment.isActive || hasKeptChild) keptIds += comment.id
            return comment.id in keptIds
        }
        allComments.forEach { keep(it) }
        val comments = allComments.filter { it.id in keptIds }
            .sortedWith(
                compareBy(
                    { Instant.parse(it.createdAt) },
                    { it.id })
            )
        // Un mismo autor puede comentar varias veces: se resuelve cada ID solo una vez por carga.
        // Se consultan todos los autores porque la verificación del correo no se copia en los comentarios.
        val authorIds = comments.filter { it.isActive }.mapNotNull { it.userId }.toSet()
        val authors = if (authorIds.isEmpty()) emptyMap() else users.getByIds(authorIds)
        val commentsByParentId = comments.groupBy { it.parentCommentId }
        // Incluye los marcadores: sus respuestas deben seguir colgando de ellos y no subir a la raíz.
        val visibleCommentIds = comments.map { it.id }.toSet()
        val visitedCommentIds = mutableSetOf<Int>()
        val thread = mutableListOf<CommentThreadItem>()
        fun appendComment(
            comment: CommentInfo,
            depth: Int
        ) {
            if (!visitedCommentIds.add(comment.id)) return
            thread += if (comment.isActive) {
                CommentThreadItem(
                    comment = comment,
                    depth = depth,
                    likes = comment.likesCount,
                    isLiked = comment.id in likedIds,
                    authorImageUrl = comment.userProfileImageUrl?.takeIf { it.isNotBlank() }
                        ?: authors[comment.userId]?.profileImageUrl,
                    authorIsVerified = authors[comment.userId]?.let { it.isEmailVerified || it.isAdmin } == true,
                    authorIsBirthday = isBirthdayToday(authors[comment.userId]?.birthDate)
                )
            } else {
                // El marcador no expone autor, texto ni reacciones del comentario retirado.
                CommentThreadItem(
                    comment = comment,
                    depth = depth,
                    likes = 0,
                    authorImageUrl = null,
                    isDeleted = true
                )
            }
            commentsByParentId[comment.id].orEmpty().forEach {
                appendComment(
                    it,
                    depth + 1
                )
            }
        }
        comments.filter { it.parentCommentId !in visibleCommentIds }.forEach {
            appendComment(
                it,
                0
            )
        }
        // Recupera también ramas sin raíz por ciclos; visitedCommentIds evita repetir sus comentarios.
        comments.forEach {
            appendComment(
                it,
                0
            )
        }
        return thread
    }
}
