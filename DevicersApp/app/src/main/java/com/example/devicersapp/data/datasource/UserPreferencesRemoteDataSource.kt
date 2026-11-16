package com.example.devicersapp.data.datasource

import com.example.devicersapp.ui.models.UserPreferences

/**
 * Contrato común para almacenar preferencias
 * independientemente del backend utilizado.
 */
interface UserPreferencesRemoteDataSource {

    suspend fun getPreferences(
        userId: Int
    ): UserPreferences

    suspend fun updatePreferences(
        userId: Int,
        preferences: UserPreferences
    ): UserPreferences
}
