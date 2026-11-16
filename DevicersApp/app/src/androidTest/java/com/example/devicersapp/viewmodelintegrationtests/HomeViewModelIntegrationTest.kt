package com.example.devicersapp.viewmodelintegrationtests

import com.example.devicersapp.data.repository.CelebrationRepository
import com.example.devicersapp.data.repository.ChatRepository
import com.example.devicersapp.data.repository.FollowRepository
import com.example.devicersapp.data.repository.NotificationRepository
import com.example.devicersapp.data.repository.ReviewBookmarkRepository
import com.example.devicersapp.data.repository.ReviewDislikeRepository
import com.example.devicersapp.data.repository.ReviewLikeRepository
import com.example.devicersapp.data.repository.ReviewRepository
import com.example.devicersapp.data.repository.UserPreferencesRepository
import com.example.devicersapp.data.repository.UserRepository
import com.example.devicersapp.ui.screens.home.HomeViewModel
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
 * Prueba de integración de [HomeViewModel] con sus repositorios reales sobre los emuladores de
 * Firebase: la pestaña Siguiendo muestra las reseñas de una cuenta seguida.
 */
@HiltAndroidTest
class HomeViewModelIntegrationTest {

    @get:Rule
    val hiltRule = HiltAndroidRule(this)

    @Inject lateinit var reviewRepository: ReviewRepository
    @Inject lateinit var userRepository: UserRepository
    @Inject lateinit var reviewLikeRepository: ReviewLikeRepository
    @Inject lateinit var reviewDislikeRepository: ReviewDislikeRepository
    @Inject lateinit var reviewBookmarkRepository: ReviewBookmarkRepository
    @Inject lateinit var notificationRepository: NotificationRepository
    @Inject lateinit var chatRepository: ChatRepository
    @Inject lateinit var followRepository: FollowRepository
    @Inject lateinit var celebrationRepository: CelebrationRepository
    @Inject lateinit var userPreferencesRepository: UserPreferencesRepository

    private val scenario = ViewModelTestScenario()
    private lateinit var viewModel: HomeViewModel

    @Before
    fun setUp() = runBlocking {
        hiltRule.inject()
        scenario.create()
        viewModel = HomeViewModel(
            articleReviews = reviewRepository,
            users = userRepository,
            reviewLikes = reviewLikeRepository,
            reviewDislikes = reviewDislikeRepository,
            reviewBookmarks = reviewBookmarkRepository,
            notifications = notificationRepository,
            chats = chatRepository,
            follows = followRepository,
            celebrations = celebrationRepository,
            userPreferences = userPreferencesRepository
        )
    }

    @Test
    fun onFollowingClick_afterFollowingAuthor_showsOnlyFollowedAuthorsReviews() = runBlocking {
        // Arrange: el usuario autenticado empieza sin seguir a nadie y luego sigue al autor.
        assertThat(followRepository.getFollowedUserIds(VIEWER_ID)).isEmpty()
        followRepository.setFollowing(VIEWER_ID, AUTHOR_ID, following = true).getOrThrow()

        // Act: abrir la pestaña Siguiendo, que escucha las reseñas de las cuentas seguidas.
        viewModel.onFollowingClick()
        val state = viewModel.uiState.awaitState {
            !it.isForYouSelected && !it.isLoading && (it.feedReviews.isNotEmpty() || it.errorMessageResId != null)
        }

        // Assert: aparece la reseña del autor seguido y ninguna de otras cuentas.
        assertThat(state.errorMessageResId).isNull()
        assertThat(state.feedReviews.map { it.authorId }.toSet()).containsExactly(AUTHOR_ID)
        val review = state.feedReviews.first { it.reviewId == CONTENT_ID }
        assertThat(review.authorUsername).isEqualTo(AUTHOR_USERNAME)
        assertThat(review.title).isEqualTo(REVIEW_TITLE)
        assertThat(review.productName).isEqualTo("Producto VM")
    }

    @After
    fun tearDown() = runBlocking {
        // Retira el listener de Siguiendo antes de borrar los documentos que está escuchando.
        if (::viewModel.isInitialized) viewModel.onStop()
        scenario.cleanUp()
    }
}
