package com.example.devicersapp.ui.screens.own_profile

import com.example.devicersapp.data.repository.UserRepository
import com.example.devicersapp.data.repository.CelebrationRepository
import com.example.devicersapp.data.repository.ReviewRepository
import com.example.devicersapp.ui.models.toProfileContent
import com.example.devicersapp.ui.models.toReviewContent

import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.devicersapp.ui.utils.adaptive.AppWindowSize
import androidx.lifecycle.ViewModel
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.viewModelScope
import com.example.devicersapp.R
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

/** Consulta el perfil asociado al usuario actual de Firebase Auth. */
@HiltViewModel
class OwnProfileViewModel @Inject constructor(
    private val users: UserRepository,
    private val reviews: ReviewRepository,
    private val auth: com.example.devicersapp.data.repository.AuthRepository,
    private val savedStateHandle: SavedStateHandle,
    private val celebrations: CelebrationRepository,
) : ViewModel() {
    private val _uiState = MutableStateFlow(OwnProfileState())
    val uiState: StateFlow<OwnProfileState> = _uiState
    private var loadJob: Job? = null
    private var hasResumed = false

    init {
        val deleteReviewId = savedStateHandle.get<Int>("deleteReviewId")?.takeIf { it > 0 }
        if (deleteReviewId != null) deleteReviewAndLoadProfile(deleteReviewId) else loadProfile()

    }

    /** Ajusta el perfil sin recargar datos ni interrumpir operaciones del usuario. */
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
                },
                // Descuenta los 20 dp del contenedor para obtener un margen total del 10 %.
                editButtonHorizontalPadding = if (windowSize == AppWindowSize.Intermediate) {
                    windowWidth * 0.1f - 20.dp
                } else 0.dp
            )
        }
    }

    /** Refresca al volver del editor; la primera carga ya se inicia en init. */
    fun onResume() {
        if (hasResumed) loadProfile()
        hasResumed = true
    }

    /** Cierra la sesión mantenida por Firebase Auth y borra la vista previa de celebraciones de este teléfono. */
    fun signOut() {
        celebrations.clearPreview()
        auth.signOut()
    }

    /** Refresca las reseñas creadas, la biografía y los conteos del usuario de la sesión actual. */
    fun loadProfile() {
        if (_uiState.value.deleting) return
        savedStateHandle.get<Int>("pendingDeleteReviewId")?.let {
            deleteReviewAndLoadProfile(
                it,
                retry = true
            )
            return
        }
        loadJob?.cancel()
        startLoading()
        loadJob = viewModelScope.launch {
            try {
                fetchProfile()
            } catch (exception: CancellationException) {
                throw exception
            } catch (exception: Exception) {
                _uiState.update {
                    it.copy(
                        loading = false,
                        errorMessageResId = R.string.own_profile_load_error
                    )
                }
            }
        }
    }

    /** Ejecuta la eliminación desde el destino para que salir del detalle no cancele la escritura. */
    fun deleteReviewAndLoadProfile(
        reviewId: Int,
        retry: Boolean = false
    ) {
        if (!retry && savedStateHandle.get<Int>("pendingDeleteReviewId") == reviewId &&
            _uiState.value.errorMessageResId != null
        ) return
        if (_uiState.value.deleting) return
        if (savedStateHandle.get<Int>("completedDeleteReviewId") == reviewId) {
            loadProfile()
            return
        }
        loadJob?.cancel()
        savedStateHandle["pendingDeleteReviewId"] = reviewId
        startLoading(deleting = true)
        loadJob = viewModelScope.launch {
            try {
                val userId = users.getAuthenticatedUser().id
                check(reviews.getReviewById(reviewId).getOrThrow().userId == userId)
                reviews.deleteReview(reviewId).getOrThrow()
                savedStateHandle["completedDeleteReviewId"] = reviewId
                savedStateHandle.remove<Int>("pendingDeleteReviewId")
                // Mantiene la pantalla de carga hasta que el perfil ya refleje la eliminación.
                fetchProfile()
            } catch (exception: CancellationException) {
                throw exception
            } catch (exception: Exception) {
                val error = if (savedStateHandle.get<Int>("pendingDeleteReviewId") != null)
                    R.string.review_delete_error else R.string.own_profile_load_error
                _uiState.update {
                    it.copy(
                        loading = false,
                        deleting = false,
                        errorMessageResId = error
                    )
                }
            }
        }
    }

    private fun startLoading(deleting: Boolean = false) {
        _uiState.update {
            it.copy(
                loading = true,
                deleting = deleting,
                errorMessageResId = null,
                profile = null,
                reviews = emptyList()
            )
        }
    }

    /** Reenvía el correo de verificación y muestra si se envió o el motivo del fallo. */
    fun onResendVerificationEmail() {
        if (_uiState.value.verificationEmailSending) return
        _uiState.update {
            it.copy(
                verificationEmailSending = true,
                verificationMessageResId = null,
                verificationErrorMessage = null
            )
        }
        viewModelScope.launch {
            val result = auth.sendEmailVerification()
            _uiState.update {
                it.copy(
                    verificationEmailSending = false,
                    verificationMessageResId = if (result.isSuccess) R.string.email_verification_sent else null,
                    verificationErrorMessage = result.exceptionOrNull()?.message
                )
            }
        }
    }

    private suspend fun fetchProfile() {
        val storedUser = users.getAuthenticatedUser()
        // Si el usuario ya pulsó el enlace, el perfil se marca antes de leerlo; un fallo conserva lo guardado.
        val user = try {
            users.syncEmailVerification(storedUser)
        } catch (exception: CancellationException) {
            throw exception
        } catch (exception: Exception) {
            storedUser
        }
        val data = users.getProfile(user.id)
        val content = data.user.toProfileContent(
            data.reviews.size,
            data.followerCount,
            data.followingCount
        )
        // La simulación del administrador solo añade la torta a su propio perfil, en este teléfono.
        val profile = content.copy(isBirthday = content.isBirthday || celebrations.isBirthdayPreviewEnabled())
        val contents = data.reviews.map { it.toReviewContent() }
        val userId = user.id
        _uiState.update {
            it.copy(
                userId = userId.toString(),
                displayName = user.username,
                email = user.email,
                profileImageUrl = user.profileImageUrl,
                profile = profile,
                reviews = contents,
                loading = false,
                deleting = false,
                isEmailVerified = data.user.isEmailVerified,
                isAdmin = data.user.isAdmin
            )
        }
    }

}
