package com.example.devicersapp.data.repository

import com.example.devicersapp.data.datasource.*
import com.example.devicersapp.ui.models.*

import com.example.devicersapp.data.config.BackendConfig
import com.example.devicersapp.data.utils.Utils
import android.net.Uri
import java.util.UUID
import java.util.concurrent.TimeoutException
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.withTimeoutOrNull

/** Centraliza perfiles, proyecciones públicas y edición, usando la fuente seleccionada. */
class UserRepository(
    private val source: UserRemoteDataSource,
    private val reviews: ReviewRepository,
    private val storage: StorageRemoteDataSource,
    private val messaging: MessagingRemoteDataSource,
    private val follows: FollowRepository,
    private val auth: AuthRemoteDataSource
) {
    /** Resuelve el perfil por el UID actual de Auth sin conservar una copia global. */
    suspend fun getAuthenticatedUser(): UserInfo {
        val uid = Utils.getCurrentUserId()
        check(uid.isNotBlank()) { "No hay un usuario autenticado." }
        return checkNotNull(source.findByFirebaseUid(uid)) { "No existe el perfil del usuario autenticado." }
    }

    suspend fun getUsers(excludeUserId: Int? = null): List<UserInfo> = source.getUsers(excludeUserId)
    suspend fun getById(userId: Int): UserInfo = source.getById(userId)
    suspend fun getByIds(userIds: Set<Int>): Map<Int, UserInfo> = source.getByIds(userIds)

    /** Proporciona el conteo y las páginas de reseñas del perfil solicitado. */
    suspend fun countProfileReviews(userId: Int): Int = reviews.countActiveReviewsByUser(userId)

    suspend fun getProfileReviewPage(userId: Int, cursor: ReviewCursor?): List<ReviewInfo> =
        reviews.getReviewPage(userId, cursor)

    suspend fun attachProfileReviewProducts(records: List<ReviewInfo>, user: UserInfo): List<ReviewInfo> =
        reviews.attachProfileProducts(records, user)
    suspend fun getSummaries(userIds: Set<Int>): List<UserSummary> =
        source.getByIds(userIds).values.filter { it.isActive }.map { it.toUserSummary() }

    suspend fun findByFirebaseUid(firebaseUid: String): UserInfo? = source.findByFirebaseUid(firebaseUid)
    suspend fun createIfMissing(draft: UserDraft): UserInfo = source.createIfMissing(draft)
    suspend fun updateProfile(
        userId: Int,
        changes: UserChanges
    ): UserInfo {
        changes.username?.let { require(it.isNotBlank()) }
        return source.updateProfile(
            userId,
            changes
        )
    }

    /** Marca el perfil como verificado; lo usan las cuentas sociales, que se consideran verificadas. */
    suspend fun markEmailVerified(userId: Int): UserInfo =
        source.updateProfile(
            userId,
            UserChanges(isEmailVerified = true)
        )

    /**
     * Copia al perfil la verificación que Firebase Auth confirma para la cuenta actual.
     * Firebase solo informa la verificación al propio usuario; guardarla en el perfil permite que los
     * demás vean la palomita. Un perfil ya verificado se devuelve sin consultar Firebase.
     */
    suspend fun syncEmailVerification(user: UserInfo): UserInfo {
        if (user.isEmailVerified) return user
        return if (auth.reloadEmailVerification()) markEmailVerified(user.id) else user
    }

    /** Sincroniza la verificación del usuario autenticado sin bloquear el flujo que la invoca. */
    suspend fun syncAuthenticatedEmailVerification(): Result<Unit> =
        withTimeoutOrNull(EMAIL_VERIFICATION_TIMEOUT_MS) {
            repositoryResult {
                if (Utils.getCurrentUser() == null) return@repositoryResult
                syncEmailVerification(getAuthenticatedUser())
                Unit
            }
        } ?: Result.failure(TimeoutException("Sincronizar la verificación superó el tiempo de espera."))

    /** Publica la foto en una ruta nueva y actualiza el perfil mediante la implementación elegida. */
    suspend fun saveProfile(
        userId: Int,
        firebaseUid: String,
        changes: UserChanges,
        photo: Uri?
    ): UserInfo {
        val image = photo?.let {
            storage.uploadImage(
                "profileImages/$firebaseUid/${UUID.randomUUID()}.jpg",
                it
            )
        }
        return updateProfile(
            userId,
            changes.copy(profileImageUrl = image ?: changes.profileImageUrl)
        )
    }

    /** Agrega datos de usuario, reseñas y relaciones sin crear un repositorio por pantalla. */
    suspend fun getProfile(userId: Int): UserProfileInfo = coroutineScope {
        val user = async { getById(userId) }
        val records = async { reviews.getReviewSummariesByUser(userId) }
        val currentId = getAuthenticatedUser().id
        val followed = async { currentId != userId && userId in follows.getFollowedUserIds(currentId) }
        val profile = user.await()
        UserProfileInfo(
            profile,
            records.await(),
            profile.followersCount,
            profile.followsCount,
            followed.await()
        )
    }

    /**
     * Guarda en el perfil de la sesión actual el token FCM de este dispositivo, para que las Cloud
     * Functions puedan enviarle notificaciones push. Sin sesión iniciada no hay perfil al que asociarlo.
     */
    suspend fun registerFcmToken(token: String? = null): Result<Unit> =
        // Sin conexión, guardar el token no debe bloquear el acceso a la aplicación.
        withTimeoutOrNull(FCM_TOKEN_TIMEOUT_MS) {
            repositoryResult {
                if (!BackendConfig.USE_FIRESTORE) {
                    messaging.disablePush()
                    return@repositoryResult
                }
                if (Utils.getCurrentUser() == null) return@repositoryResult
                source.updateFcmToken(
                    getAuthenticatedUser().id,
                    token ?: messaging.getToken()
                )
            }
        } ?: Result.failure(TimeoutException("Guardar el token FCM superó el tiempo de espera."))

    private companion object {
        const val FCM_TOKEN_TIMEOUT_MS = 5_000L
        const val EMAIL_VERIFICATION_TIMEOUT_MS = 5_000L
    }
}
