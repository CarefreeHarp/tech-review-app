package com.example.devicersapp.ui.screens.own_profile

import android.net.Uri
import com.example.devicersapp.data.repository.SuperlikeRepository
import com.example.devicersapp.data.repository.UserRepository
import com.example.devicersapp.data.repository.CelebrationRepository
import com.example.devicersapp.data.repository.ReviewRepository
import com.example.devicersapp.ui.models.toProfileContent
import com.example.devicersapp.ui.models.toReviewContent
import com.example.devicersapp.ui.models.ReviewContent
import com.example.devicersapp.ui.models.ReviewCursor
import com.example.devicersapp.ui.models.UserInfo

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
    private val superlikes: SuperlikeRepository,
    private val reviews: ReviewRepository,
    private val auth: com.example.devicersapp.data.repository.AuthRepository,
    private val savedStateHandle: SavedStateHandle,
    private val reliability: com.example.devicersapp.data.repository.ReliabilityRepository,
    private val celebrations: CelebrationRepository,
) : ViewModel() {
    private val _uiState = MutableStateFlow(OwnProfileState())
    val uiState: StateFlow<OwnProfileState> = _uiState
    private var loadJob: Job? = null
    private var superlikeBalanceJob: Job? = null
    private var superlikePaymentJob: Job? = null
    private var hasResumed = false
    private var pageJob: Job? = null
    private var reviewCursor: ReviewCursor? = null
    private var profileUser: UserInfo? = null
    private var hasMoreSourceReviews = true
    private var visibleReviewLimit = 10

    init {
        val deleteReviewId = savedStateHandle.get<Int>("deleteReviewId")?.takeIf { it > 0 }
        if (deleteReviewId != null) deleteReviewAndLoadProfile(deleteReviewId) else loadProfile()

    }

    /** Abre los paquetes desde el panel del perfil y observa el saldo de la cuenta. */
    fun openSuperlikeShop() {
        superlikeBalanceJob?.cancel()
        _uiState.update {
            it.copy(
                superlikeShopVisible = true,
                superlikeLoading = true,
                superlikeError = false
            )
        }
        superlikeBalanceJob = viewModelScope.launch {
            try {
                superlikes.observeBalance().collect { balance ->
                    _uiState.update { it.copy(superlikeBalance = balance) }
                }
            } catch (error: Exception) {
                if (error is CancellationException) throw error
                _uiState.update { it.copy(superlikeError = true) }
            }
        }
        viewModelScope.launch {
            try {
                val packages = superlikes.packages()
                _uiState.update {
                    it.copy(
                        superlikePackages = packages,
                        superlikeLoading = false
                    )
                }
            } catch (error: Exception) {
                if (error is CancellationException) throw error
                _uiState.update { it.copy(superlikeLoading = false, superlikeError = true) }
            }
        }
    }

    /** Prepara una compra y escucha su estado al regresar del navegador. */
    fun purchaseSuperlikes(packageId: String) {
        if (_uiState.value.superlikeLoading) return
        _uiState.update { it.copy(superlikeLoading = true, superlikeError = false) }
        viewModelScope.launch {
            try {
                val payment = superlikes.prepare(packageId)
                superlikePaymentJob?.cancel()
                _uiState.update { it.copy(superlikePaymentStatus = "pending") }
                superlikePaymentJob = viewModelScope.launch {
                    try {
                        superlikes.observePayment(payment.reference).collect { status ->
                            _uiState.update { it.copy(superlikePaymentStatus = status) }
                        }
                    } catch (error: Exception) {
                        if (error is CancellationException) throw error
                        _uiState.update { it.copy(superlikeError = true) }
                    }
                }
                val url = Uri.parse("https://checkout.wompi.co/p/").buildUpon()
                    .appendQueryParameter("public-key", payment.publicKey)
                    .appendQueryParameter("currency", payment.currency)
                    .appendQueryParameter("amount-in-cents", payment.amountInCents.toString())
                    .appendQueryParameter("reference", payment.reference)
                    .appendQueryParameter("signature:integrity", payment.signature)
                    .build().toString()
                _uiState.update { it.copy(superlikeCheckoutUrl = url, superlikeLoading = false) }
            } catch (error: Exception) {
                if (error is CancellationException) throw error
                _uiState.update { it.copy(superlikeLoading = false, superlikeError = true) }
            }
        }
    }

    /** Cierra el menú y libera la escucha del saldo. */
    fun closeSuperlikeShop() {
        superlikeBalanceJob?.cancel()
        _uiState.update { it.copy(superlikeShopVisible = false) }
    }

    /** Consume la dirección después de abrir el navegador. */
    fun clearSuperlikeCheckoutUrl() {
        _uiState.update { it.copy(superlikeCheckoutUrl = null) }
    }

    /** Informa que Android no pudo abrir el checkout. */
    fun onSuperlikeCheckoutFailed() {
        _uiState.update { it.copy(superlikeCheckoutUrl = null, superlikeError = true) }
    }

    /** Ajusta el perfil sin recargar datos ni interrumpir operaciones del usuario. */
    /** Alterna el detalle de los parámetros de confiabilidad. */
    fun onReliabilityToggle() {
        _uiState.update { it.copy(reliabilityExpanded = !it.reliabilityExpanded) }
    }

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

    /** Busca en todas las páginas, no solo en las reseñas ya visibles. */
    fun onReviewSearchTextChanged(text: String) {
        visibleReviewLimit = 10
        _uiState.update { it.copy(reviewSearchText = text) }
        // Durante una recarga, la propia recarga aplica el texto nuevo al terminar.
        if (!_uiState.value.loading && !_uiState.value.refreshing) requestReviews()
    }

    /** Solicita diez coincidencias adicionales al llegar al final. */
    fun loadMoreReviews() {
        val current = _uiState.value
        if (current.loading || current.refreshing || current.loadingMore || !current.hasMoreReviews) return
        visibleReviewLimit += 10
        requestReviews()
    }

    /** Reintenta la página conservando las reseñas que ya se muestran. */
    fun retryMoreReviews() {
        requestReviews()
    }

    private fun requestReviews() {
        pageJob?.cancel()
        _uiState.update { it.copy(loadingMore = true, loadMoreError = null) }
        pageJob = viewModelScope.launch {
            try {
                fillReviews()
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (error: Exception) {
                _uiState.update {
                    it.copy(
                        loadingMore = false,
                        loadMoreError = R.string.own_profile_load_error
                    )
                }
            }
        }
    }

    /**
     * Completa las reseñas hasta llenar el límite visible. Las páginas se acumulan aparte y se publican
     * juntas al final, así una recarga no vacía la cuadrícula mientras llegan las nuevas.
     *
     * @param replace Empieza desde cero en vez de continuar las reseñas ya cargadas.
     */
    private suspend fun fillReviews(replace: Boolean = false) {
        val user = profileUser ?: return
        var loaded = if (replace) emptyList() else _uiState.value.reviews
        while (hasMoreSourceReviews &&
            filterReviews(loaded, _uiState.value.reviewSearchText).size < visibleReviewLimit
        ) {
            val page = reviews.getReviewPage(user.id, reviewCursor)
            val contents = reviews.attachProfileProducts(
                records = page.filter { it.isActive },
                user = user
            ).map { it.toReviewContent() }
            if (page.isNotEmpty()) {
                val last = page.last()
                reviewCursor = ReviewCursor(last.createdAt, last.id)
            }
            hasMoreSourceReviews = page.size == 10
            loaded = loaded + contents
        }
        _uiState.update {
            val matches = filterReviews(loaded, it.reviewSearchText)
            it.copy(
                reviews = loaded,
                filteredReviews = matches.take(visibleReviewLimit),
                hasMoreReviews = matches.size > visibleReviewLimit || hasMoreSourceReviews,
                loadingMore = false,
                loadMoreError = null
            )
        }
    }

    private fun filterReviews(
        reviews: List<ReviewContent>,
        searchText: String
    ): List<ReviewContent> {
        val query = searchText.trim()
        if (query.isEmpty()) return reviews
        return reviews.filter { review ->
            review.productName?.contains(query, ignoreCase = true) == true ||
                review.title?.contains(query, ignoreCase = true) == true
        }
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
        pageJob?.cancel()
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

    /** Recarga el perfil al deslizar hacia abajo, conservando el perfil visible hasta tener el nuevo. */
    fun onRefresh() {
        val current = _uiState.value
        if (current.loading || current.refreshing || current.deleting) return
        loadJob?.cancel()
        pageJob?.cancel()
        _uiState.update { it.copy(refreshing = true, loadingMore = false, loadMoreError = null) }
        loadJob = viewModelScope.launch {
            try {
                fetchProfile()
            } catch (exception: CancellationException) {
                throw exception
            } catch (exception: Exception) {
                _uiState.update {
                    it.copy(
                        refreshing = false,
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
        pageJob?.cancel()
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
                // Una carga completa sustituye a cualquier recarga por deslizamiento que estuviera en curso.
                refreshing = false,
                deleting = deleting,
                errorMessageResId = null,
                profile = null,
                reviews = emptyList(),
                filteredReviews = emptyList(),
                loadingMore = false,
                hasMoreReviews = false,
                loadMoreError = null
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
        profileUser = user
        reviewCursor = null
        hasMoreSourceReviews = true
        visibleReviewLimit = 10
        val reviewCount = reviews.countActiveReviewsByUser(user.id)
        // Si la confiabilidad falla o aún no se calcula, el perfil se muestra igual.
        val userReliability = reliability.getUserReliability(user.id).getOrNull()
        val profile = user.toProfileContent(
            reviewCount,
            user.followersCount,
            user.followsCount
        )
        val profileWithBirthday = profile.copy(isBirthday = profile.isBirthday || celebrations.isBirthdayPreviewEnabled())
        _uiState.update {
            it.copy(
                userId = user.id.toString(),
                displayName = user.username,
                email = user.email,
                profileImageUrl = user.profileImageUrl,
                profile = profileWithBirthday,
                deleting = false,
                isEmailVerified = user.isEmailVerified,
                reliability = userReliability,
                isAdmin = user.isAdmin
            )
        }
        // startLoading ya vació la cuadrícula en una carga normal; en una recarga se reemplaza al terminar.
        fillReviews(replace = true)
        _uiState.update { it.copy(loading = false, refreshing = false) }
    }

}
