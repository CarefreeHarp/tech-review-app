package com.example.devicersapp.ui.screens.profile_saved_reviews

import androidx.compose.ui.unit.Dp
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.devicersapp.R
import com.example.devicersapp.data.repository.*
import com.example.devicersapp.ui.models.*
import com.example.devicersapp.ui.utils.adaptive.AppWindowSize
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

/** Consulta los guardados del usuario actual sin una copia global de su sesión. */
@HiltViewModel
class ProfileSavedReviewsViewModel @Inject constructor(
    private val users: UserRepository,
    private val bookmarks: ReviewBookmarkRepository,
    private val reviews: ReviewRepository,
    private val celebrations: CelebrationRepository
) : ViewModel() {
    private val _uiState = MutableStateFlow(ProfileSavedReviewsState())
    val uiState: StateFlow<ProfileSavedReviewsState> = _uiState
    private var loadJob: Job? = null

    init {
        loadSavedReviews()
    }

    /** Ajusta columnas y márgenes sin recargar los guardados ni alterar la selección. */
    fun onWindowWidthChanged(windowWidth: Dp) {
        val windowSize = AppWindowSize.fromWidth(windowWidth)
        _uiState.update {
            it.copy(
                windowSize = windowSize,
                contentWidthFraction = if (windowSize == AppWindowSize.Large) 0.7f else 1f,
                reviewColumnCount = when (windowSize) {
                    AppWindowSize.Compact -> 2
                    AppWindowSize.Intermediate -> 3
                    AppWindowSize.Large -> 4
                }
            )
        }
    }

    /** Actualiza el perfil y los detalles de las reseñas guardadas desde la implementación seleccionada. */
    fun loadSavedReviews() {
        loadJob?.cancel()
        _uiState.update {
            it.copy(
                loading = true,
                errorMessageResId = null
            )
        }
        loadJob = viewModelScope.launch {
            try {
                val user = users.getAuthenticatedUser()
                val profile = users.getProfile(user.id)
                val saved = bookmarks.getReviewBookmarks(user.id).map {
                    reviews.getReviewDetail(it.reviewId).getOrThrow().toReviewContent()
                }
                val content = user.toProfileContent(
                    profile.reviews.size,
                    profile.followerCount,
                    profile.followingCount
                )
                _uiState.update {
                    it.copy(
                        // Es el perfil propio, así que también muestra la torta simulada por el administrador.
                        profile = content.copy(
                            isBirthday = content.isBirthday || celebrations.isBirthdayPreviewEnabled()
                        ),
                        profileImageUrl = user.profileImageUrl,
                        email = user.email,
                        savedReviews = saved,
                        loading = false
                    )
                }
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (error: Exception) {
                _uiState.update {
                    it.copy(
                        loading = false,
                        errorMessageResId = R.string.profile_saved_load_error
                    )
                }
            }
        }
    }

    /** Selecciona visualmente la pestaña de reseñas. */
    fun onReviewsSelected() {
        _uiState.update { it.copy(isReviewsSelected = true) }
    }

    /** Selecciona visualmente la pestaña de guardados. */
    fun onSavedSelected() {
        _uiState.update { it.copy(isReviewsSelected = false) }
    }
}
