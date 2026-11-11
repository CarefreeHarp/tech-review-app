package com.example.devicersapp.ui.screens.user_preferences

import androidx.compose.ui.unit.Dp
import com.example.devicersapp.ui.utils.adaptive.AppWindowSize
import androidx.lifecycle.ViewModel
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import javax.inject.Inject

/** Expone únicamente la presentación vacía; no consulta usuarios, sesión ni servicios remotos. */
@HiltViewModel
class UserPreferencesViewModel @Inject constructor() : ViewModel() {
    private val _uiState = MutableStateFlow(UserPreferencesState())
    val uiState = _uiState.asStateFlow()

    /** Ajusta el ancho del contenido con los mismos márgenes amplios de la pantalla de acceso. */
    fun onWindowWidthChanged(windowWidth: Dp) {
        val windowSize = AppWindowSize.fromWidth(windowWidth)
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
