package com.example.devicersapp.data.datasource.implementations.firestore

import com.example.devicersapp.data.datasource.*
import com.example.devicersapp.ui.models.*
import com.example.devicersapp.data.dto.ResponseDTO.firestore.*
import com.example.devicersapp.data.dto.ResponseDTO.shared.*
import com.example.devicersapp.data.dto.RequestDTO.firestore.*
import com.google.firebase.firestore.*
import kotlinx.coroutines.tasks.await
import javax.inject.Inject

/** Implementa las operaciones de seguimientos con las rutas y campos de Firestore v9. */
class FollowRemoteDataSourceFirestoreImplementation @Inject constructor(
    private val firestore: FirebaseFirestore
) : FollowRemoteDataSource {
    /** Guarda los dos sentidos, sus contadores y la notificación en una sola transacción. */
    override suspend fun setFollowing(
        followerId: Int,
        followedId: Int,
        following: Boolean
    ): FollowStatus {
        require(followerId > 0 && followedId > 0 && followerId != followedId)
        val users = firestore.collection("users")
        val actorRef = users.document(followerId.toString())
        val targetRef = users.document(followedId.toString())
        val followRef = actorRef.collection("follows").document(followedId.toString())
        val followerRef = targetRef.collection("followers").document(followerId.toString())
        val notifications = firestore.collection("notifications")
        val sequence = firestore.collection("counters").document("next_id")
        // El SDK cliente consulta fuera de la transacción, igual que en los likes de reseñas.
        val previousNotifications = notifications.whereEqualTo(
            "user_id",
            followedId
        ).get(Source.SERVER).await()
            .documents.filter { it.getString("type") == NotificationTypes.FOLLOW && it.getLong("actor_user_id") == followerId.toLong() }
        val firstNotificationId = if (following) {
            sequence.get(Source.SERVER).await().getLong("next_notification_id")?.toInt()
                ?: ((notifications.orderBy(
                    "id",
                    Query.Direction.DESCENDING
                ).limit(1).get(Source.SERVER).await()
                    .documents.firstOrNull()?.integer("id") ?: 0) + 1)
        } else 0
        return firestore.runTransaction { transaction ->
            val actor = transaction.get(actorRef)
            val target = transaction.get(targetRef)
            check(actor.exists() && target.exists()) { "No existe uno de los perfiles." }
            val existingFollow = transaction.get(followRef)
            val followExists = existingFollow.exists()
            val followerExists = transaction.get(followerRef).exists()
            val notificationId = if (following && !followExists) {
                var nextNotificationId =
                    transaction.get(sequence).getLong("next_notification_id")?.toInt() ?: firstNotificationId
                check(nextNotificationId > 0)
                while (transaction.get(notifications.document(nextNotificationId.toString())).exists()) {
                    check(nextNotificationId < Int.MAX_VALUE) { "Se agotaron los IDs de notificación." }
                    nextNotificationId++
                }
                nextNotificationId
            } else null
            val followDelta = (if (following) 1 else 0) - (if (followExists) 1 else 0)
            val followerDelta = (if (following) 1 else 0) - (if (followerExists) 1 else 0)
            val followersCount = ((target.getLong("followers_count")?.toInt() ?: 0) + followerDelta).coerceAtLeast(0)
            // Todas las lecturas terminan antes de escribir. Repetir el mismo estado no duplica relaciones.
            if (following) {
                if (!followExists) transaction.set(
                    followRef,
                    mapOf(
                        "followed_id" to followedId,
                        "created_at" to FieldValue.serverTimestamp(),
                        "notification_id" to notificationId
                    )
                )
                if (!followerExists) transaction.set(
                    followerRef,
                    mapOf(
                        "follower_id" to followerId,
                        "created_at" to FieldValue.serverTimestamp()
                    )
                )
            } else {
                transaction.delete(followRef)
                transaction.delete(followerRef)
                existingFollow.getLong("notification_id")
                    ?.let { transaction.delete(notifications.document(it.toString())) }
            }
            if (followDelta != 0) transaction.update(
                actorRef,
                "follows_count",
                ((actor.getLong("follows_count")?.toInt() ?: 0) + followDelta).coerceAtLeast(0)
            )
            if (followerDelta != 0) transaction.update(
                targetRef,
                "followers_count",
                followersCount
            )
            if (!following || notificationId != null) previousNotifications.forEach { transaction.delete(it.reference) }
            notificationId?.let { id ->
                transaction.set(
                    notifications.document(id.toString()),
                    CreateNotificationFirestoreDto(
                        user_id = followedId,
                        actor_user_id = followerId,
                        type = NotificationTypes.FOLLOW,
                        review_id = null,
                        comment_id = null
                    ).fields(id)
                )
                transaction.set(
                    sequence,
                    mapOf("next_notification_id" to id.toLong() + 1),
                    SetOptions.merge()
                )
            }
            FollowStatus(
                following,
                followersCount
            )
        }.await()
    }

    override suspend fun getFollowers(userId: Int): List<FollowInfo> {
        require(userId > 0)
        return firestore.collection("users").document(userId.toString()).collection("followers").get(Source.SERVER)
            .await().documents
            .map { it.toFollowerFirestoreDto().toFollowInfo(userId) }
    }

    override suspend fun getFollowing(userId: Int): List<FollowInfo> {
        require(userId > 0)
        return firestore.collection("users").document(userId.toString()).collection("follows").get(Source.SERVER)
            .await().documents
            .map { it.toFollowFirestoreDto().toFollowInfo(userId) }
    }


    override suspend fun getRelationshipState(
        followerId: Int,
        followedId: Int
    ): FollowRelationshipState {
        require(followerId > 0 && followedId > 0)

        if (followerId == followedId) {
            return FollowRelationshipState.NOT_FOLLOWING
        }

        val users = firestore.collection("users")

        val followRef = users.document(followerId.toString())
            .collection("follows")
            .document(followedId.toString())

        val requestRef = users.document(followedId.toString())
            .collection("follow_requests")
            .document(followerId.toString())

        if (followRef.get(Source.SERVER).await().exists()) {
            return FollowRelationshipState.FOLLOWING
        }

        if (requestRef.get(Source.SERVER).await().exists()) {
            return FollowRelationshipState.REQUESTED
        }

        return FollowRelationshipState.NOT_FOLLOWING
    }


    override suspend fun sendFollowRequest(
        requesterId: Int,
        targetId: Int
    ): FollowStatus {
        require(
            requesterId > 0 &&
                    targetId > 0 &&
                    requesterId != targetId
        )

        val users = firestore.collection("users")

        val requesterRef = users.document(requesterId.toString())
        val targetRef = users.document(targetId.toString())

        val preferencesRef = targetRef
            .collection("preferences")
            .document("visibility")

        val followRef = requesterRef
            .collection("follows")
            .document(targetId.toString())

        val requestRef = targetRef
            .collection("follow_requests")
            .document(requesterId.toString())

        return firestore.runTransaction { transaction ->

            val requester = transaction.get(requesterRef)
            val target = transaction.get(targetRef)
            val preferences = transaction.get(preferencesRef)
            val existingFollow = transaction.get(followRef)
            val existingRequest = transaction.get(requestRef)

            check(requester.exists() && target.exists()) {
                "Uno de los perfiles no existe."
            }

            val followersCount =
                target.getLong("followers_count")?.toInt() ?: 0

            if (existingFollow.exists()) {
                return@runTransaction FollowStatus(
                    isFollowing = true,
                    followersCount = followersCount,
                    relationshipState =
                        FollowRelationshipState.FOLLOWING
                )
            }

            check(
                preferences.getBoolean("is_private_account") == true
            ) {
                "La cuenta de destino no es privada."
            }

            if (!existingRequest.exists()) {
                transaction.set(
                    requestRef,
                    mapOf(
                        "requester_id" to requesterId,
                        "target_id" to targetId,
                        "status" to "pending",
                        "created_at" to FieldValue.serverTimestamp()
                    )
                )
            }

            FollowStatus(
                isFollowing = false,
                followersCount = followersCount,
                relationshipState =
                    FollowRelationshipState.REQUESTED
            )
        }.await()
    }


    override suspend fun cancelFollowRequest(
        requesterId: Int,
        targetId: Int
    ): FollowStatus {
        require(
            requesterId > 0 &&
                    targetId > 0 &&
                    requesterId != targetId
        )

        val users = firestore.collection("users")

        val targetRef = users.document(targetId.toString())

        val requestRef = targetRef
            .collection("follow_requests")
            .document(requesterId.toString())

        val followRef = users.document(requesterId.toString())
            .collection("follows")
            .document(targetId.toString())

        return firestore.runTransaction { transaction ->

            val target = transaction.get(targetRef)
            val existingRequest = transaction.get(requestRef)
            val existingFollow = transaction.get(followRef)

            check(target.exists()) {
                "El perfil de destino no existe."
            }

            if (existingRequest.exists()) {
                transaction.delete(requestRef)
            }

            val isFollowing = existingFollow.exists()

            FollowStatus(
                isFollowing = isFollowing,
                followersCount =
                    target.getLong("followers_count")?.toInt() ?: 0,
                relationshipState = if (isFollowing) {
                    FollowRelationshipState.FOLLOWING
                } else {
                    FollowRelationshipState.NOT_FOLLOWING
                }
            )
        }.await()
    }


    override suspend fun getPendingFollowRequests(
        targetId: Int
    ): List<FollowRequestInfo> {
        require(targetId > 0)

        val snapshot = firestore.collection("users")
            .document(targetId.toString())
            .collection("follow_requests")
            .get(Source.SERVER)
            .await()

        return snapshot.documents.mapNotNull { document ->
            val requesterId = document.getLong("requester_id")
                ?.toInt()
                ?: return@mapNotNull null

            val requestTargetId = document.getLong("target_id")
                ?.toInt()
                ?: return@mapNotNull null

            if (
                requestTargetId != targetId ||
                document.getString("status") != "pending"
            ) {
                return@mapNotNull null
            }

            FollowRequestInfo(
                requesterId = requesterId,
                targetId = requestTargetId,
                createdAt = document.getTimestamp("created_at")
                    ?.toDate()
                    ?.toInstant()
                    ?.toString()
            )
        }
    }


    override suspend fun respondToFollowRequest(
        targetId: Int,
        requesterId: Int,
        accept: Boolean
    ): FollowStatus {
        require(
            targetId > 0 &&
                    requesterId > 0 &&
                    targetId != requesterId
        )

        val users = firestore.collection("users")

        val targetRef = users.document(targetId.toString())
        val requesterRef = users.document(requesterId.toString())

        val requestRef = targetRef
            .collection("follow_requests")
            .document(requesterId.toString())

        val followRef = requesterRef
            .collection("follows")
            .document(targetId.toString())

        val followerRef = targetRef
            .collection("followers")
            .document(requesterId.toString())

        return firestore.runTransaction { transaction ->

            // Primero: todas las lecturas.
            val target = transaction.get(targetRef)
            val requester = transaction.get(requesterRef)
            val request = transaction.get(requestRef)
            val follow = transaction.get(followRef)
            val follower = transaction.get(followerRef)

            check(target.exists() && requester.exists()) {
                "Uno de los perfiles no existe."
            }

            check(request.exists()) {
                "La solicitud ya no está pendiente."
            }

            check(
                request.getString("status") == "pending" &&
                        request.getLong("requester_id") == requesterId.toLong() &&
                        request.getLong("target_id") == targetId.toLong()
            ) {
                "Los datos de la solicitud no son válidos."
            }

            var followersCount =
                target.getLong("followers_count")?.toInt() ?: 0

            // Después: todas las escrituras.
            if (accept) {
                if (!follow.exists()) {
                    transaction.set(
                        followRef,
                        mapOf(
                            "followed_id" to targetId,
                            "created_at" to FieldValue.serverTimestamp()
                        )
                    )

                    transaction.update(
                        requesterRef,
                        "follows_count",
                        (requester.getLong("follows_count")
                            ?.toInt() ?: 0) + 1
                    )
                }

                if (!follower.exists()) {
                    transaction.set(
                        followerRef,
                        mapOf(
                            "follower_id" to requesterId,
                            "created_at" to FieldValue.serverTimestamp()
                        )
                    )

                    followersCount += 1

                    transaction.update(
                        targetRef,
                        "followers_count",
                        followersCount
                    )
                }
            }

            // La solicitud deja de estar pendiente tanto
            // al aceptarla como al rechazarla.
            transaction.delete(requestRef)

            val isFollowing =
                accept || follow.exists()

            FollowStatus(
                isFollowing = isFollowing,
                followersCount = followersCount,
                relationshipState = if (isFollowing) {
                    FollowRelationshipState.FOLLOWING
                } else {
                    FollowRelationshipState.NOT_FOLLOWING
                }
            )
        }.await()
    }


}
