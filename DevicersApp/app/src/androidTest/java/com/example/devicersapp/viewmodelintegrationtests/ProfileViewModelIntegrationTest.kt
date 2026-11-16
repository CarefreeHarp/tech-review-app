package com.example.devicersapp.viewmodelintegrationtests

import com.example.devicersapp.R
import com.example.devicersapp.data.repository.FollowRepository
import com.example.devicersapp.data.repository.ReliabilityRepository
import com.example.devicersapp.data.repository.UserPreferencesRepository
import com.example.devicersapp.data.repository.UserRepository
import com.example.devicersapp.ui.screens.profile.ProfileViewModel
import com.google.common.truth.Truth.assertThat
import dagger.hilt.android.testing.HiltAndroidRule
import dagger.hilt.android.testing.HiltAndroidTest
import javax.inject.Inject
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Before
import org.junit.Rule
import org.junit.Test

/**
 * Prueba de integración de [ProfileViewModel] con [UserRepository] y [FollowRepository] reales
 * sobre los emuladores de Firebase: carga el perfil de otro usuario y lo sigue.
 */
@HiltAndroidTest
class ProfileViewModelIntegrationTest {

    @get:Rule
    val hiltRule = HiltAndroidRule(this)

    @Inject lateinit var userRepository: UserRepository
    @Inject lateinit var followRepository: FollowRepository
    @Inject lateinit var reliabilityRepository: ReliabilityRepository
    @Inject lateinit var userPreferencesRepository: UserPreferencesRepository

    private val scenario = ViewModelTestScenario()
    private lateinit var viewModel: ProfileViewModel

    @Before
    fun setUp() = runBlocking {
        hiltRule.inject()
        scenario.create()
        viewModel = ProfileViewModel(userRepository, followRepository, reliabilityRepository, userPreferencesRepository)
    }

    @Test
    fun loadProfile_thenFollow_showsAuthorDataAndIncreasesFollowers() = runBlocking {
        // Act 1: abrir el perfil del autor.
        viewModel.loadProfile(AUTHOR_ID.toString())
        val loaded = viewModel.uiState.awaitState { !it.loading && (it.profile != null || it.error != null) }

        // Assert 1: la información corresponde al usuario sembrado y todavía no se le sigue.
        assertThat(loaded.error).isNull()
        assertThat(loaded.isOwnProfile).isFalse()
        val profile = checkNotNull(loaded.profile)
        assertThat(profile.id).isEqualTo(AUTHOR_ID.toString())
        assertThat(profile.username).isEqualTo(AUTHOR_USERNAME)
        assertThat(profile.biography).isEqualTo(AUTHOR_BIOGRAPHY)
        assertThat(loaded.reviews.map { it.title }).containsExactly(REVIEW_TITLE)
        assertThat(loaded.isFollowed).isFalse()
        assertThat(profile.followers()).isEqualTo("0")

        // Act 2: seguir al autor. El botón cambia de inmediato; se espera la confirmación remota.
        viewModel.onFollowClick()
        val followed = viewModel.uiState.awaitState { !it.followInProgress && (it.isFollowed || it.followError != null) }

        // Assert 2: el estado y el contador reflejan el seguimiento confirmado por Firestore.
        assertThat(followed.followError).isNull()
        assertThat(followed.isFollowed).isTrue()
        assertThat(checkNotNull(followed.profile).followers()).isEqualTo("1")
        // La relación quedó guardada: el usuario autenticado ahora sigue al autor.
        assertThat(followRepository.getFollowedUserIds(VIEWER_ID)).contains(AUTHOR_ID)
    }

    @After
    fun tearDown() = runBlocking { scenario.cleanUp() }

    /** Número visible en la estadística de seguidores del perfil. */
    private fun com.example.devicersapp.ui.models.ProfileContent.followers(): String? =
        stats.first { it.labelResId == R.string.profile_followers }.number
}
