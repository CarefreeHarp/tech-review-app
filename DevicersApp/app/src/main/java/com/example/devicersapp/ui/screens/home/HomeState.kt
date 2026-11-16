package com.example.devicersapp.ui.screens.home

import com.example.devicersapp.ui.utils.adaptive.AppWindowSize
import com.example.devicersapp.ui.models.ReviewShareState
import com.example.devicersapp.ui.models.SuperlikePackage

import androidx.annotation.StringRes
import com.example.devicersapp.ui.models.FeedReviewContent
import com.example.devicersapp.ui.models.ReviewDislikeStatus
import com.example.devicersapp.ui.models.Holiday

/**
 * Representa el estado visible de la pantalla principal.
 *
 * @param feedReviews Reseñas obtenidas del backend, de la más reciente a la más antigua.
 * @param isLoading Indica si hay una carga del feed en curso.
 * @param isRefreshing Indica una recarga pedida al deslizar; el feed actual sigue visible hasta reemplazarse.
 * @param errorMessageResId Mensaje del último error de carga, o `null` si la carga fue exitosa.
 * @param isForYouSelected Indica si la pestaña Para ti está seleccionada.
 * @param allFeedReviews Reseñas consultadas para la pestaña activa, antes de aplicar cambios de presentación.
 * @param pendingLikeReviewIds Reseñas cuyo like se está guardando; ignoran toques repetidos hasta confirmarse.
 * @param contentWidthFraction Fracción central disponible para las pestañas y el feed.
 * @param windowSize Categoría de ancho que determina la presentación del encabezado de las reseñas.
 * @param birthdayGreetingUsername Usuario al que se felicita hoy; `null` oculta el saludo de cumpleaños.
 * @param holiday Festividad que decora el Home hoy, o `null` en un día normal.
 * @param playHolidayAnimation Indica si debe caer la lluvia de adornos; ocurre una vez por apertura de la app.
 */
data class HomeState(
    val showProductRequestConfirmation: Boolean = false,
    // Notificaciones llegadas desde la última visita a actividad; cero oculta el número de la campana.
    val unseenNotificationCount: Int = 0,
    val notificationCheckFailed: Boolean = false,
    val share: ReviewShareState = ReviewShareState(),
    val feedReviews: List<FeedReviewContent> = emptyList(),
    val isLoading: Boolean = false,
    val isRefreshing: Boolean = false,
    val isLoadingMore: Boolean = false,
    val hasMoreReviews: Boolean = false,
    @param:StringRes val loadMoreError: Int? = null,
    @param:StringRes val errorMessageResId: Int? = null,
    val isForYouSelected: Boolean = true,
    val allFeedReviews: List<FeedReviewContent> = emptyList(),
    val pendingLikeReviewIds: Set<Int> = emptySet(),
    val superlikeCounts: Map<Int, Int> = emptyMap(),
    val superlikedIds: Set<Int> = emptySet(),
    val superlikeReviewId: Int? = null,
    val superlikePackages: List<SuperlikePackage> = emptyList(),
    val superlikeBalance: Int = 0,
    val superlikeBalanceLoaded: Boolean = false,
    val superlikeInProgress: Boolean = false,
    val superlikeError: Boolean = false,
    val superlikePaymentStatus: String? = null,
    val checkoutUrl: String? = null,
    val dislikeStatuses: Map<Int, ReviewDislikeStatus> = emptyMap(),
    val windowSize: AppWindowSize = AppWindowSize.Compact,
    val contentWidthFraction: Float = 1f,
    val birthdayGreetingUsername: String? = null,
    val holiday: Holiday? = null,
    val playHolidayAnimation: Boolean = false
)
