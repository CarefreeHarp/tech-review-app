package com.example.devicersapp.data.datasource.implementations.firestore

import com.example.devicersapp.data.datasource.UserPreferencesRemoteDataSource
import com.example.devicersapp.ui.models.UserPreferences
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.Source
import com.google.firebase.firestore.SetOptions
import kotlinx.coroutines.tasks.await
import javax.inject.Inject

class UserPreferencesRemoteDataSourceFirestoreImplementation
@Inject constructor(
    private val firestore: FirebaseFirestore
) : UserPreferencesRemoteDataSource {

    private fun preferencesRef(userId: Int) =
        firestore.collection("users")
            .document(userId.toString())
            .collection("preferences")
            .document("visibility")

    override suspend fun getPreferences(
        userId: Int
    ): UserPreferences {
        require(userId > 0)

        val document = preferencesRef(userId)
            .get(Source.SERVER)
            .await()

        //PRUEBA LOGCAT

        android.util.Log.d(
            "DEVICERS_PREFS",
            "GET userId=$userId, " +
                    "exists=${document.exists()}, " +
                    "hide_like_counts=${document.getBoolean("hide_like_counts")}"
        )


        if (!document.exists()) {
            return UserPreferences()
        }

        return UserPreferences(
            isPrivateAccount =
                document.getBoolean("is_private_account")
                    ?: false,
            hideLikeCounts =
                document.getBoolean("hide_like_counts")
                    ?: false
        )
    }

    override suspend fun updatePreferences(
        userId: Int,
        preferences: UserPreferences
    ): UserPreferences {
        require(userId > 0)

        val fields = mapOf(
            "is_private_account" to
                    preferences.isPrivateAccount,
            "hide_like_counts" to
                    preferences.hideLikeCounts
        )

        preferencesRef(userId)
            .set(fields, SetOptions.merge())
            .await()

        return getPreferences(userId)
    }
}
