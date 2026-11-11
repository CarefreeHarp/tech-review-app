package com.example.devicersapp.ui.screens.profile_search_results
import androidx.compose.ui.unit.Dp
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.devicersapp.R
import com.example.devicersapp.data.repository.*
import com.example.devicersapp.ui.models.*
import com.example.devicersapp.ui.utils.adaptive.AppWindowSize
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject
import com.example.devicersapp.ui.screens.search_profile.SearchProfileState

/** Consulta perfiles a partir del usuario actual de Firebase Auth. */
@HiltViewModel
class ProfileSearchResultsViewModel @Inject constructor(
    private val users: UserRepository,
    private val reviews: ReviewRepository,
    private val follows: FollowRepository
) : ViewModel() {
    private val _uiState = MutableStateFlow(ProfileSearchResultsState())
    val uiState = _uiState.asStateFlow()
    private var profiles: List<ProfileSearchResultContent> = emptyList()
    private var searchFilters = SearchProfileState()
    /** Ajusta los márgenes sin repetir la búsqueda ni alterar seguimientos pendientes. */
    fun onWindowWidthChanged(windowWidth: Dp) {
        val windowSize = AppWindowSize.fromWidth(windowWidth)
        _uiState.update {
            it.copy(
                windowSize = windowSize,
                contentWidthFraction = when (windowSize) {
                    AppWindowSize.Compact -> 1f
                    AppWindowSize.Intermediate -> 0.9f
                    AppWindowSize.Large -> 0.7f
                }
            )
        }
    }

    /** Carga la identidad bajo demanda y conserva los resultados solo en el estado de esta pantalla. */

    fun loadResults(filters: SearchProfileState) {
        if (_uiState.value.loading ||
            _uiState.value.followsInProgress.isNotEmpty()
        ) return

        searchFilters = filters

        _uiState.update {
            it.copy(
                loading = true,
                error = null,
                followError = null,
                searchText = filters.searchText
            )
        }

        viewModelScope.launch {
            try {
                val currentId = users.getAuthenticatedUser().id

                val followedIds = follows.getFollowedUserIds(currentId)

                val counts = reviews.getReviews()
                    .getOrThrow()
                    .filter { it.isActive }
                    .groupingBy { it.userId }
                    .eachCount()

                profiles = users.getUsers(currentId)
                    .filter { it.isActive }
                    .map {
                        it.toSearchContent(counts[it.id] ?: 0)
                    }

                _uiState.update {
                    it.copy(
                        results = filteredProfiles(
                            searchFilters,
                            followedIds
                        ),
                        followedUserIds = followedIds,
                        loading = false
                    )
                }

            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (error: Exception) {
                _uiState.update {
                    it.copy(
                        loading = false,
                        error = R.string.profile_search_load_error
                    )
                }
            }
        }
    }

    /** Actualiza el filtro visible de la lista. */
    fun onSearchTextChange(searchText: String) {

        searchFilters = searchFilters.copy(
            searchText = searchText
        )

        _uiState.update {
            it.copy(
                searchText = searchText,
                results = filteredProfiles(
                    searchFilters,
                    it.followedUserIds
                )
            )
        }
    }

    /** Actualiza el seguimiento de inmediato y restaura la relación original si falla la persistencia. */
    fun onFollowClick(profileId: String) {
        val id = profileId.toIntOrNull()?.takeIf { it > 0 } ?: return
        val original = _uiState.value
        if (original.loading || id in original.followsInProgress || profiles.none { it.id == profileId }) return
        val wasFollowed = id in original.followedUserIds
        val following = !wasFollowed
        _uiState.update { state ->
            val followedIds = if (following) state.followedUserIds + id else state.followedUserIds - id
            state.copy(
                followedUserIds = followedIds,
                results = filteredProfiles(searchFilters, followedIds),
                followsInProgress = state.followsInProgress + id,
                followError = null
            )
        }
        viewModelScope.launch {
            try {
                val actor = users.getAuthenticatedUser()
                val status = follows.setFollowing(
                    actor.id,
                    id,
                    following
                ).getOrThrow()
                _uiState.update { state ->
                    val followedIds = if (status.isFollowing) state.followedUserIds + id else state.followedUserIds - id
                    state.copy(
                        followedUserIds = followedIds,
                        results = filteredProfiles(searchFilters, followedIds),
                        followsInProgress = state.followsInProgress - id
                    )
                }
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (error: Exception) {
                _uiState.update { state ->
                    val followedIds = if (wasFollowed) state.followedUserIds + id else state.followedUserIds - id
                    state.copy(
                        followedUserIds = followedIds,
                        results = filteredProfiles(searchFilters, followedIds),
                        followsInProgress = state.followsInProgress - id,
                        followError = R.string.profile_follow_error
                    )
                }
            }
        }
    }

    private fun filteredProfiles(
        filters: SearchProfileState,
        followedUserIds: Set<Int>
    ): List<ProfileSearchResultContent> {

        val searchText = filters.searchText.trim()
        val username = filters.username.trim()
        val interests = filters.interests.trim()

        val filtered = profiles.filter { profile ->

            // Búsqueda general: nombre de usuario o biografía.
            val matchesSearch =
                searchText.isEmpty() ||
                        profile.username.orEmpty().contains(searchText, ignoreCase = true) ||
                        profile.biography.orEmpty().contains(searchText, ignoreCase = true)

            // Filtro específico por nombre de usuario.
            val matchesUsername =
                username.isEmpty() ||
                        profile.username.orEmpty().contains(username, ignoreCase = true)

            // Filtro por intereses.
            val matchesInterests =
                interests.isEmpty() ||
                        profile.biography.orEmpty().contains(interests, ignoreCase = true)

            // Cantidad mínima de reseñas.
            val matchesReviews =
                (profile.reviewCount ?: 0) >= filters.minimumReviews.toInt()

            // Relación con el usuario autenticado.
            val matchesRelationship = when (filters.relationship) {
                "following" -> profile.id.toIntOrNull() in followedUserIds
                else -> true
            }

            matchesSearch &&
                    matchesUsername &&
                    matchesInterests &&
                    matchesReviews &&
                    matchesRelationship
        }

        // Ordenamiento de resultados.
        return when (filters.sortBy) {
            "reviews" -> filtered.sortedByDescending {
                it.reviewCount ?: 0
            }

            else -> filtered.sortedBy {
                it.username.orEmpty().lowercase()
            }
        }
    }
}
