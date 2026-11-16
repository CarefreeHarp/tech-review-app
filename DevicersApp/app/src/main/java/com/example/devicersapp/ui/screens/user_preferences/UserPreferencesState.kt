package com.example.devicersapp.ui.screens.user_preferences

import androidx.annotation.StringRes
import com.example.devicersapp.R
import com.example.devicersapp.ui.models.UserPreferences
import com.example.devicersapp.ui.utils.adaptive.AppWindowSize

data class UserPreferencesState(
    val windowSize: AppWindowSize = AppWindowSize.Compact,
    val contentWidthFraction: Float = 1f,

    @param:StringRes
    val titleResId: Int = R.string.user_preferences_title,

    val preferences: UserPreferences = UserPreferences(),

    val isLoading: Boolean = true,
    val isSaving: Boolean = false,
    val errorMessage: String? = null
)
