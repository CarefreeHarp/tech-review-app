package com.example.devicersapp.data.repository

import com.example.devicersapp.data.datasource.UserPreferencesRemoteDataSource
import com.example.devicersapp.ui.models.UserPreferences
import javax.inject.Inject

class UserPreferencesRepository @Inject constructor(
    private val source: UserPreferencesRemoteDataSource,
    private val users: UserRepository
) {

    suspend fun getMyPreferences(): UserPreferences {
        val user = users.getAuthenticatedUser()
        return source.getPreferences(user.id)
    }

    suspend fun updateMyPreferences(
        preferences: UserPreferences
    ): UserPreferences {
        val user = users.getAuthenticatedUser()

        return source.updatePreferences(
            user.id,
            preferences
        )
    }

    suspend fun getUserPreferences(
        userId: Int
    ): UserPreferences {
        return source.getPreferences(userId)
    }
}
