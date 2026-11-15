package com.example.devicersapp.ui.screens.profile_search_results

import com.example.devicersapp.ui.models.ProfileSearchResultContent
import com.example.devicersapp.ui.utils.adaptive.AppWindowSize
import com.example.devicersapp.ui.models.FollowRelationshipState

/** Representa la consulta, los resultados de perfiles en la búsqueda. */
data class ProfileSearchResultsState(
    val windowSize: AppWindowSize = AppWindowSize.Compact,
    val contentWidthFraction: Float = 1f,
    val loading: Boolean = false,
    val error: Int? = null,
    val results: List<ProfileSearchResultContent> = emptyList(),
    val searchText: String = "",
    val followedUserIds: Set<Int> = emptySet(),
    val followsInProgress: Set<Int> = emptySet(),
    val followError: Int? = null,
    val relationshipStates: Map<Int, FollowRelationshipState> = emptyMap(),
    val privateAccountIds: Set<Int> = emptySet()
)
