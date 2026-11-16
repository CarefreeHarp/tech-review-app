package com.example.devicersapp.ui.screens.user_preferences

import androidx.compose.ui.unit.Dp
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.devicersapp.data.repository.UserPreferencesRepository
import com.example.devicersapp.ui.utils.adaptive.AppWindowSize
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class UserPreferencesViewModel @Inject constructor(
    private val repository: UserPreferencesRepository
) : ViewModel() {

    private val _uiState =
        MutableStateFlow(UserPreferencesState())

    val uiState = _uiState.asStateFlow()

    init {
        loadPreferences()
    }

    fun loadPreferences() {
        if (_uiState.value.isSaving) return

        viewModelScope.launch {
            _uiState.update {
                it.copy(
                    isLoading = true,
                    errorMessage = null
                )
            }

            try {
                val preferences =
                    repository.getMyPreferences()

                _uiState.update {
                    it.copy(
                        preferences = preferences,
                        isLoading = false
                    )
                }
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (error: Exception) {
                _uiState.update {
                    it.copy(
                        isLoading = false,
                        errorMessage =
                            "No se pudieron cargar las preferencias."
                    )
                }
            }
        }
    }

    fun onPrivateAccountChanged(enabled: Boolean) {
        val current = _uiState.value

        if (current.isLoading || current.isSaving) return

        savePreferences(
            current.preferences.copy(
                isPrivateAccount = enabled
            )
        )
    }

    fun onHideLikeCountsChanged(enabled: Boolean) {
        val current = _uiState.value

        if (current.isLoading || current.isSaving) return

        savePreferences(
            current.preferences.copy(
                hideLikeCounts = enabled
            )
        )
    }

    private fun savePreferences(
        newPreferences: com.example.devicersapp.ui.models.UserPreferences
    ) {
        if (_uiState.value.isSaving) return

        viewModelScope.launch {
            _uiState.update {
                it.copy(
                    isSaving = true,
                    errorMessage = null
                )
            }

            try {
                val saved =
                    repository.updateMyPreferences(
                        newPreferences
                    )

                _uiState.update {
                    it.copy(
                        preferences = saved,
                        isSaving = false
                    )
                }
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (error: Exception) {
                _uiState.update {
                    it.copy(
                        isSaving = false,
                        errorMessage =
                            "No se pudieron guardar los cambios."
                    )
                }
            }
        }
    }

    fun onWindowWidthChanged(windowWidth: Dp) {
        val windowSize =
            AppWindowSize.fromWidth(windowWidth)

        _uiState.update {
            it.copy(
                windowSize = windowSize,
                contentWidthFraction = when (windowSize) {
                    AppWindowSize.Compact -> 1f
                    AppWindowSize.Intermediate -> 0.8f
                    AppWindowSize.Large -> 0.6f
                }
            )
        }
    }
}
