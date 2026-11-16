package com.example.devicersapp.data.repository

import com.example.devicersapp.data.datasource.*
import com.example.devicersapp.ui.models.*

import java.time.Instant
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

/** Centraliza reseñas, feed y detalle; las estrategias de transporte quedan dentro de los DataSources. */
class ReviewRepository(
    private val source: ReviewRemoteDataSource,
    private val products: ProductRepository,
    private val users: UserRemoteDataSource,
    private val comments: CommentRepository,
    private val likes: ReviewLikeRemoteDataSource
) {
    suspend fun getReviews(): Result<List<ReviewInfo>> = repositoryResult { source.getReviews() }

    /** Consulta una página sin descargar las demás reseñas. */
    suspend fun getReviewPage(userId: Int?, cursor: ReviewCursor?): List<ReviewInfo> =
        source.getReviewPage(userId, cursor)

    /** Consulta una página combinada de autores seguidos. */
    suspend fun getReviewsPageByUsers(userIds: Set<Int>, cursor: ReviewCursor?): List<ReviewInfo> =
        source.getReviewsPageByUsers(userIds, cursor)

    /** Construye tarjetas solo para las reseñas de una página. */
    suspend fun getFeedPage(records: List<ReviewInfo>, currentUserId: Int): List<FeedReviewContent> =
        buildFeedReviews(records, currentUserId, true)

    /** Observa la primera página de autores seguidos para detectar publicaciones nuevas. */
    fun listenRecentReviews(userIds: Set<Int>): Flow<List<ReviewInfo>> = source.listenRecentReviews(userIds)

    /** Cuenta todas las reseñas activas para el encabezado del perfil. */
    suspend fun countActiveReviewsByUser(userId: Int): Int = source.countActiveReviewsByUser(userId)

    /** Resuelve únicamente los productos de la página que va a mostrarse. */
    suspend fun attachProfileProducts(
        records: List<ReviewInfo>,
        user: UserInfo
    ): List<ReviewInfo> = coroutineScope {
        val articles = records.map { it.articleId }.distinct().associateWith { id ->
            async { products.getProductById(id).getOrThrow() }
        }
        records.map { review ->
            review.copy(
                article = articles.getValue(review.articleId).await(),
                user = user
            )
        }
    }
    /** Obtiene las reseñas publicadas en las últimas 24 horas que pueden aparecer en el mapa. */
    // Calculamos hace 24 horas a partir del momento de la consulta y enviamos esa fecha al
    // DataSource. Aunque la limpieza de ubicaciones antiguas todavía no haya ocurrido,
    // la consulta del mapa sigue solicitando solamente las reseñas recientes.
    suspend fun getRecentMapReviews(): Result<List<MapReview>> = repositoryResult {
        source.getRecentMapReviews(Instant.now().minusSeconds(24 * 60 * 60))
    }
    suspend fun getReviewById(reviewId: Int): Result<ReviewInfo> = repositoryResult { source.getReviewById(reviewId) }
    suspend fun getReviewsByUser(userId: Int): Result<List<ReviewInfo>> =
        repositoryResult { source.getReviewsByUser(userId) }

    suspend fun getReviewsByProduct(productId: Int): Result<List<ReviewInfo>> =
        repositoryResult { source.getReviewsByProduct(productId) }

    /** Comprueba en la fuente configurada todas las reseñas existentes de la persona. */
    suspend fun hasUserReviewForProduct(
        userId: Int,
        productId: Int
    ): Result<Boolean> = repositoryResult {
        source.getReviewsByUser(userId).any { it.articleId == productId }
    }

    /** Vuelve a consultar antes de publicar para detectar cambios desde la selección del producto. */
    suspend fun createReview(draft: ReviewDraft): Result<ReviewInfo> = repositoryResult {
        if (source.getReviewsByUser(draft.userId).any { it.articleId == draft.articleId }) {
            throw ReviewAlreadyExistsException()
        }
        source.createReview(draft)
    }
    suspend fun updateReview(
        reviewId: Int,
        changes: ReviewChanges
    ): Result<ReviewInfo> = repositoryResult {
        source.updateReview(
            reviewId,
            changes
        )
    }

    suspend fun deleteReview(reviewId: Int): Result<Unit> = repositoryResult { source.deleteReview(reviewId) }

    /** Reúne artículo y autor para las tarjetas de un perfil con lecturas agrupadas. */
    suspend fun getReviewSummariesByUser(userId: Int): List<ReviewInfo> = coroutineScope {
        val records = source.getReviewsByUser(userId).filter { it.isActive }
        if (records.isEmpty()) return@coroutineScope emptyList()
        val articles = async { products.getProducts(includeInactive = true).getOrThrow().associateBy { it.id } }
        val author = async { users.getById(userId) }
        val catalog = articles.await()
        val profile = author.await()
        records.map {
            it.copy(
                article = checkNotNull(catalog[it.articleId]),
                user = profile
            )
        }
            .sortedByDescending { Instant.parse(it.createdAt) }
    }

    /**
     * Resuelve las referencias requeridas por el detalle y conserva los contadores persistidos.
     * Con [currentUserId] también indica si ese usuario ya dio like a la reseña.
     */
    suspend fun getReviewDetail(
        reviewId: Int,
        currentUserId: Int? = null
    ): Result<ReviewDetailInfo> = repositoryResult {
        val review = source.getReviewById(reviewId)
        if (!review.isActive) throw NoSuchElementException("La reseña ya no está disponible.")
        coroutineScope {
            val article = async { products.getProductById(review.articleId).getOrThrow() }
            val author = async { review.userId?.let { users.getById(it) } }
            val thread = async {
                comments.getThread(
                    review.id,
                    currentUserId
                )
            }
            val liked = async {
                currentUserId != null && review.id in likes.getLikedReviewIds(
                    currentUserId,
                    setOf(review.id)
                )
            }
            ReviewDetailInfo(
                review.copy(isLiked = liked.await()),
                article.await(),
                author.await(),
                thread.await()
            )
        }
    }

    /**
     * Obtiene tarjetas del feed con consultas agrupadas y promedios de reseñas activas.
     * Con [currentUserId] también marca las reseñas a las que ese usuario ya dio like.
     * [authorIds] restringe la consulta a cuentas seguidas; vacío devuelve un feed vacío.
     */
    suspend fun getFeedReviews(
        currentUserId: Int? = null,
        authorIds: Set<Int>? = null
    ): Result<List<FeedReviewContent>> = repositoryResult {
        val records = if (authorIds == null) source.getReviews() else source.getReviewsByUsers(authorIds)
        buildFeedReviews(
            records,
            currentUserId,
            authorIds != null
        )
    }

    /** Mantiene las tarjetas de Home al día utilizando la misma proyección que la consulta puntual. */
    fun listenFeedReviews(
        currentUserId: Int,
        authorIds: Set<Int>? = null
    ): Flow<List<FeedReviewContent>> =
        source.listenReviews(authorIds).map {
            buildFeedReviews(
                it,
                currentUserId,
                authorIds != null
            )
        }

    /** Resuelve productos, autores y likes para cada versión de las reseñas activas. */
    private suspend fun buildFeedReviews(
        records: List<ReviewInfo>,
        currentUserId: Int?,
        filteredByAuthor: Boolean
    ): List<FeedReviewContent> {
        val reviews = records.filter { it.isActive }
        if (reviews.isEmpty()) return emptyList()
        return coroutineScope {
            val articles = async {
                reviews.map { it.articleId }.distinct().associateWith { id ->
                    async { products.getProductById(id).getOrThrow() }
                }.mapValues { (_, product) -> product.await() }.filterValues { it.isActive }
            }
            val authors = async { users.getByIds(reviews.mapNotNull { it.userId }.toSet()) }
            val liked = async {
                currentUserId?.let { userId ->
                    likes.getLikedReviewIds(
                        userId,
                        reviews.map { it.id }.toSet()
                    )
                }.orEmpty()
            }
            val catalog = articles.await()
            val profiles = authors.await()
            val likedIds = liked.await()
            // En Siguiendo, el promedio incluye también reseñas de autores que no se siguen.
            val averageRatings = if (!filteredByAuthor) {
                reviews.groupBy { it.articleId }
                    .mapValues { (_, productReviews) -> productReviews.map { it.rating }.average().toFloat() }
            } else {
                reviews.map { it.articleId }.toSet()
                    .associateWith { id -> async { source.getAverageRatingByProduct(id) } }
                    .mapValues { (_, average) -> (average.await() ?: 0.0).toFloat() }
            }
            reviews.mapNotNull { review ->
                val article = catalog[review.articleId] ?: return@mapNotNull null
                val author = review.userId?.let { profiles[it] ?: return@mapNotNull null }
                FeedReviewContent(
                    reviewId = review.id,
                    productId = article.id,
                    productName = article.name,
                    productBrand = article.brandName,
                    productCategory = article.categoryName,
                    productImage = article.imageUrl,
                    productAverage = averageRatings.getValue(article.id),
                    authorId = author?.id,
                    authorUsername = author?.username,
                    authorImage = author?.profileImageUrl,
                    rating = review.rating,
                    title = review.title,
                    body = review.body,
                    likes = checkNotNull(review.likes),
                    comments = review.commentsCount,
                    createdAtMillis = Instant.parse(review.createdAt).toEpochMilli(),
                    isLiked = review.id in likedIds,
                    authorIsVerified = author?.let { it.isEmailVerified || it.isAdmin } == true,
                    authorIsBirthday = author?.let { isBirthdayToday(it.birthDate) } == true
                )
            }.sortedByDescending { it.createdAtMillis }
        }
    }
}
