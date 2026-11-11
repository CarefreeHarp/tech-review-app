package com.example.devicersapp.ui.screens.edit_review

import com.example.devicersapp.ui.utils.adaptive.AppWindowSize
import androidx.compose.ui.platform.LocalWindowInfo
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.Alignment
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.Box
import com.example.devicersapp.ui.screens.edit_review.components.EditReviewSkeleton

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.example.devicersapp.R
import com.example.devicersapp.ui.screens.edit_review.components.EditReviewStatus
import com.example.devicersapp.ui.theme.DevicersAppTheme
import com.example.devicersapp.ui.theme.LocalDevicersColors
import com.example.devicersapp.ui.utils.review_form.RateableProductCard
import com.example.devicersapp.ui.utils.review_form.RatingSelector
import com.example.devicersapp.ui.utils.review_form.ReviewForm
import com.example.devicersapp.ui.utils.scaffold.DevicersScaffold
import com.example.devicersapp.ui.utils.navigation.TopBarStyle

/** Observa el formulario de edición y comunica el guardado exitoso a la navegación. */
@Composable
fun EditReviewView(
    reviewId: Int,
    viewModel: EditReviewViewModel,
    onSaved: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    val state by viewModel.uiState.collectAsState()
    val windowWidth = with(LocalDensity.current) {
        LocalWindowInfo.current.containerSize.width.toDp()
    }
    LaunchedEffect(windowWidth) {
        viewModel.onWindowWidthChanged(windowWidth)
    }
    LaunchedEffect(reviewId) { viewModel.loadReview(reviewId) }
    LaunchedEffect(state.saved) { if (state.saved) onSaved() }
    EditReviewViewContent(
        state = state,
        onRetry = { viewModel.loadReview(reviewId) },
        onRatingChange = viewModel::onRatingChange,
        onTitleChange = viewModel::onTitleChange,
        onExperienceChange = viewModel::onExperienceChange,
        onAdvantageChange = viewModel::onAdvantageChange,
        onDisadvantageChange = viewModel::onDisadvantageChange,
        onSave = viewModel::save,
        onImproveClick = if (viewModel.canImproveWriting) viewModel::improveWriting else null,
        onUndoImproveClick = viewModel::undoImproveWriting,
        modifier = modifier.fillMaxSize().background(LocalDevicersColors.current.background)
    )
}

/** Ensambla la misma tarjeta y formulario de calificación, adaptados a guardar cambios. */
@Composable
fun EditReviewViewContent(
    state: EditReviewState,
    onRetry: () -> Unit,
    onRatingChange: (Int) -> Unit,
    onTitleChange: (String) -> Unit,
    onExperienceChange: (String) -> Unit,
    onAdvantageChange: (String) -> Unit,
    onDisadvantageChange: (String) -> Unit,
    onSave: () -> Unit,
    onImproveClick: (() -> Unit)? = null,
    onUndoImproveClick: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    val colors = LocalDevicersColors.current
    // Centra el contenido dentro de los márgenes definidos por el estado de pantalla.
    Box(
        modifier = modifier.fillMaxSize(),
        contentAlignment = Alignment.TopCenter
    ) {
        val contentModifier = Modifier
            .fillMaxHeight()
            .fillMaxWidth(state.contentWidthFraction)
        // Mantiene los datos escritos durante el envío y bloquea las acciones del formulario.
        if (state.loading) {
            EditReviewSkeleton(
                modifier = contentModifier,
                state = state
            )
            return@Box
        }
        if (state.product == null || !state.canEdit) {
            EditReviewStatus(
                state = state,
                onRetry = onRetry,
                modifier = contentModifier
            )
            return@Box
        }
        val listState = rememberLazyListState()

        // Los errores generales se muestran al inicio del formulario. El rechazo por lenguaje
        // ofensivo permanece abajo, encima del botón, sin desplazar la lista hacia el título.
        LaunchedEffect(state.errorResId) {
            if (state.errorResId != null && state.errorResId != R.string.review_offensive_content_error) {
                listState.animateScrollToItem(FORM_ITEM_INDEX)
            }
        }

        LazyColumn(
            modifier = contentModifier.padding(horizontal = if (state.windowSize == AppWindowSize.Compact) 20.dp else 0.dp),
            state = listState
        ) {
            item {
                Spacer(Modifier.height(20.dp))
                Text(
                    stringResource(R.string.edit_review_description),
                    style = MaterialTheme.typography.bodyMedium,
                    color = colors.textSecondary
                )
                Spacer(Modifier.height(20.dp))
                RateableProductCard(
                    product = state.product,
                    onChangeProduct = {})
                Spacer(Modifier.height(24.dp))
            }
            item {
                RatingSelector(
                    rating = state.rating,
                    onRatingChange = onRatingChange,
                    enabled = !state.saving && !state.saved
                )
                Spacer(Modifier.height(28.dp))
            }
            item {
                state.errorResId?.takeUnless { it == R.string.review_offensive_content_error }?.let {
                    Text(
                        stringResource(it),
                        color = colors.error
                    )
                    Spacer(Modifier.height(12.dp))
                }
                ReviewForm(
                    title = state.title,
                    onTitleChange = onTitleChange,
                    experience = state.experience,
                    onExperienceChange = onExperienceChange,
                    advantage = state.advantage,
                    onAdvantageChange = onAdvantageChange,
                    disadvantage = state.disadvantage,
                    onDisadvantageChange = onDisadvantageChange,
                    onPublishClick = onSave,
                    enabled = !state.saving && !state.saved && !state.improving,
                    submitLabelResId = R.string.edit_review_save,
                    experienceMaxLength = null,
                    onImproveClick = onImproveClick,
                    improving = state.improving,
                    onUndoImproveClick = onUndoImproveClick.takeIf { state.textBeforeImprovement != null },
                    submissionErrorResId = state.errorResId?.takeIf {
                        it == R.string.review_offensive_content_error
                    }
                )
                Spacer(Modifier.height(32.dp))
            }
        }
    }
}

/** Posición del bloque de la reseña en la lista: encabezado y producto, calificación y formulario. */
private const val FORM_ITEM_INDEX = 2

/** Muestra el formulario de edición con datos precargados para revisar su presentación. */
@Preview(
    showBackground = true,
    heightDp = 1100
)
@Composable
fun EditReviewViewPreview() {
    DevicersAppTheme {
        DevicersScaffold(topBarStyle = TopBarStyle.EditReview) { padding ->
            EditReviewViewContent(
                state = EditReviewState(
                    product = com.example.devicersapp.ui.models.ProductContent(
                        R.string.product_title,
                        R.string.product_brand_label,
                        R.drawable.no_pfp_icon,
                        R.string.review_product_image
                    ),
                    canEdit = true,
                    rating = 4,
                    title = stringResource(R.string.edit_review_title),
                    experience = stringResource(R.string.edit_review_description)
                ),
                onRetry = {},
                onRatingChange = {},
                onTitleChange = {},
                onExperienceChange = {},
                onAdvantageChange = {},
                onDisadvantageChange = {},
                onSave = {},
                modifier = Modifier.padding(padding).fillMaxSize()
            )
        }
    }
}
