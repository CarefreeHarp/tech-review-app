package com.example.devicersapp.ui.screens.assistant

import androidx.lifecycle.SavedStateHandle
import com.example.devicersapp.R
import com.example.devicersapp.data.ai.AssistantImage
import com.example.devicersapp.data.ai.AssistantImageReader
import com.example.devicersapp.data.ai.AssistantMessage
import com.example.devicersapp.data.ai.ContentModerationRepository
import com.example.devicersapp.data.ai.ModerationResult
import com.example.devicersapp.data.ai.ProductAssistantRepository
import com.example.devicersapp.data.repository.CategoryRepository
import com.example.devicersapp.data.repository.ProductRepository
import com.example.devicersapp.data.repository.ReviewRepository
import com.example.devicersapp.data.repository.UserRepository
import com.example.devicersapp.ui.models.CategoryInfo
import com.example.devicersapp.ui.models.ProductInfo
import com.example.devicersapp.ui.models.ReviewInfo
import com.example.devicersapp.ui.models.UserInfo
import com.google.common.truth.Truth.assertThat
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.every
import io.mockk.mockk
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Before
import org.junit.Test

/**
 * Pruebas de [AssistantViewModel] con repositorios simulados: el catálogo se arma con los
 * repositorios agrupados y las tarjetas solo muestran productos que existen en él.
 */
@OptIn(ExperimentalCoroutinesApi::class)
class AssistantViewModelUnitTest {

    private val dispatcher = StandardTestDispatcher()
    private lateinit var products: ProductRepository
    private lateinit var categories: CategoryRepository
    private lateinit var reviews: ReviewRepository
    private lateinit var users: UserRepository
    private lateinit var assistant: ProductAssistantRepository
    private lateinit var moderation: ContentModerationRepository
    private lateinit var images: AssistantImageReader

    private val product = ProductInfo(
        id = 1,
        categoryId = 7,
        brandId = null,
        name = "Galaxy S25",
        model = "S25",
        description = null,
        imageUrl = null,
        releaseDate = null,
        specifications = null,
        isActive = true,
        createdAt = "2026-01-01T00:00:00Z",
        updatedAt = "2026-01-01T00:00:00Z"
    )

    private fun review(id: Int, rating: Int, likes: Int) = ReviewInfo(
        id = id,
        userId = 20 + id,
        articleId = 1,
        rating = rating,
        title = null,
        body = "Texto",
        isActive = true,
        createdAt = "2026-01-01T00:00:00Z",
        updatedAt = "2026-01-01T00:00:00Z",
        likes = likes
    )

    private val author = UserInfo(
        id = 22,
        email = "autor@correo.com",
        username = "autor",
        firebaseUid = null,
        biography = null,
        profileImageUrl = null,
        notificationsLastViewedAt = null,
        isActive = true,
        createdAt = "2026-01-01T00:00:00Z",
        updatedAt = "2026-01-01T00:00:00Z"
    )

    @Before
    fun setup() {
        Dispatchers.setMain(dispatcher)
        products = mockk()
        categories = mockk()
        reviews = mockk()
        users = mockk()
        assistant = mockk()
        moderation = mockk()
        images = mockk()
        every { assistant.isAvailable } returns true
        coEvery { categories.getCategories() } returns listOf(CategoryInfo(7, null, "Celulares", null))
        coEvery { reviews.getReviews() } returns Result.success(listOf(review(1, 3, 10), review(2, 5, 1)))
        coEvery { products.getProducts() } returns Result.success(listOf(product))
        coEvery { moderation.review(any()) } returns ModerationResult(allowed = true)
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    private fun createViewModel() =
        AssistantViewModel(products, categories, reviews, users, assistant, moderation, images, SavedStateHandle())

    @Test
    fun init_loadsCatalogWithCategoryAndRatings() = runTest {
        val viewModel = createViewModel()
        advanceUntilIdle()

        val state = viewModel.uiState.value
        assertThat(state.isCatalogLoading).isFalse()
        assertThat(state.catalogErrorResId).isNull()
        assertThat(state.products[1]?.categoryName).isEqualTo("Celulares")
        assertThat(state.products[1]?.reviews).hasSize(2)
    }

    @Test
    fun init_catalogFailure_showsRetryError() = runTest {
        coEvery { products.getProducts() } returns Result.failure(Exception("sin red"))
        val viewModel = createViewModel()
        advanceUntilIdle()

        assertThat(viewModel.uiState.value.catalogErrorResId).isEqualTo(R.string.assistant_catalog_error)
    }

    @Test
    fun send_photoAndText_addsAnswerAndBestRatedReview() = runTest {
        val photo = AssistantImage("image/jpeg", "QUJD")
        coEvery { images.read("content://foto") } returns photo
        coEvery { assistant.ask(any(), any(), "¿Qué es?", photo) } returns
            Result.success(AssistantMessage(fromUser = false, text = "Parece un Galaxy S25.", productIds = listOf(1)))
        coEvery { users.getByIds(setOf(22)) } returns mapOf(22 to author)
        val viewModel = createViewModel()
        advanceUntilIdle()

        viewModel.onPhotoSelected("content://foto")
        viewModel.onTextChange("¿Qué es?")
        viewModel.send()
        advanceUntilIdle()

        val state = viewModel.uiState.value
        assertThat(state.messages).hasSize(2)
        assertThat(state.messages[0].imageUri).isEqualTo("content://foto")
        assertThat(state.messages[1].productIds).containsExactly(1)
        // La reseña destacada es la de mejor calificación, con su autor.
        assertThat(state.featuredReviews[1]?.id).isEqualTo(2)
        assertThat(state.featuredReviews[1]?.user?.username).isEqualTo("autor")
        assertThat(state.inputText).isEmpty()
        assertThat(state.selectedPhotoUri).isNull()
        assertThat(state.isSending).isFalse()
    }

    @Test
    fun send_failure_restoresQuestionAndPhoto() = runTest {
        val photo = AssistantImage("image/jpeg", "QUJD")
        coEvery { images.read(any()) } returns photo
        coEvery { assistant.ask(any(), any(), any(), any()) } returns Result.failure(Exception("503"))
        val viewModel = createViewModel()
        advanceUntilIdle()

        viewModel.onPhotoSelected("content://foto")
        viewModel.onTextChange("¿Qué es?")
        viewModel.send()
        advanceUntilIdle()

        val state = viewModel.uiState.value
        assertThat(state.messages).isEmpty()
        assertThat(state.inputText).isEqualTo("¿Qué es?")
        assertThat(state.selectedPhotoUri).isEqualTo("content://foto")
        assertThat(state.errorResId).isEqualTo(R.string.assistant_error)
    }

    @Test
    fun send_blockedByModeration_doesNotCallGemini() = runTest {
        coEvery { moderation.review(any()) } returns ModerationResult(allowed = false)
        val viewModel = createViewModel()
        advanceUntilIdle()

        viewModel.onTextChange("texto ofensivo")
        viewModel.send()
        advanceUntilIdle()

        assertThat(viewModel.uiState.value.errorResId).isEqualTo(R.string.product_chat_blocked)
        coVerify(exactly = 0) { assistant.ask(any(), any(), any(), any()) }
    }
}
