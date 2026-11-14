package com.example.devicersapp.ui.screens.map.components

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.RangeSlider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.example.devicersapp.R
import com.example.devicersapp.ui.models.MapCategoryOption
import com.example.devicersapp.ui.models.MapReviewFilters
import com.example.devicersapp.ui.theme.DevicersAppTheme
import com.example.devicersapp.ui.theme.LocalDevicersColors
import com.example.devicersapp.ui.theme.SearchControlText
import com.example.devicersapp.ui.theme.SearchHeadingText
import com.example.devicersapp.ui.utils.navigation.FilterChip
import com.example.devicersapp.ui.utils.search.FilterLabel
import com.example.devicersapp.ui.utils.search.FilterSlider
import kotlin.math.roundToInt

/**
 * Panel con los filtros del mapa: recencia, rango de calificación, categoría y personas seguidas.
 * Cada cambio se aplica de inmediato sobre los marcadores, sin botón de confirmar.
 *
 * @param filters Filtros activos.
 * @param categoryOptions Categorías presentes en las reseñas cargadas.
 * @param onFiltersChange Solicita aplicar una nueva combinación de filtros.
 * @param onClearFilters Solicita restablecer todos los filtros.
 * @param modifier Modificador aplicado al panel.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun MapFilterPanel(
    filters: MapReviewFilters,
    categoryOptions: List<MapCategoryOption>,
    onFiltersChange: (MapReviewFilters) -> Unit,
    onClearFilters: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = LocalDevicersColors.current

    Column(
        modifier = modifier
            .fillMaxWidth()
            .testTag("map_filter_panel")
            .shadow(elevation = 8.dp, shape = RoundedCornerShape(18.dp))
            .background(color = colors.surfaceSecondary, shape = RoundedCornerShape(18.dp))
            .padding(18.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = stringResource(R.string.map_filters),
                color = colors.textPrimary,
                style = SearchHeadingText
            )
            Spacer(modifier = Modifier.weight(1f))
            Text(
                text = stringResource(R.string.map_filters_clear),
                modifier = Modifier
                    .testTag("map_filter_clear")
                    .clickable(onClick = onClearFilters),
                color = colors.primaryText,
                style = SearchControlText,
                fontWeight = FontWeight.Bold
            )
        }

        // Recencia: de 1 a 24 horas, porque el mapa solo carga las reseñas del último día.
        Spacer(modifier = Modifier.height(16.dp))
        FilterValueRow(
            labelResId = R.string.map_filter_recency,
            value = stringResource(R.string.map_filter_recency_value, filters.maxAgeHours)
        )
        FilterSlider(
            value = filters.maxAgeHours.toFloat(),
            onValueChange = { onFiltersChange(filters.copy(maxAgeHours = it.roundToInt())) },
            valueRange = 1f..MapReviewFilters.MAX_AGE_HOURS.toFloat(),
            steps = MapReviewFilters.MAX_AGE_HOURS - 2,
            trackColor = colors.primary,
            modifier = Modifier.testTag("map_filter_recency")
        )

        // Calificación: rango de mínimo y máximo con el dorado de las estrellas.
        Spacer(modifier = Modifier.height(14.dp))
        FilterValueRow(
            labelResId = R.string.map_filter_rating,
            value = stringResource(R.string.map_filter_rating_value, filters.minRating, filters.maxRating)
        )
        RangeSlider(
            value = filters.minRating.toFloat()..filters.maxRating.toFloat(),
            onValueChange = { range ->
                onFiltersChange(
                    filters.copy(
                        minRating = range.start.roundToInt(),
                        maxRating = range.endInclusive.roundToInt()
                    )
                )
            },
            valueRange = MapReviewFilters.MIN_RATING.toFloat()..MapReviewFilters.MAX_RATING.toFloat(),
            steps = MapReviewFilters.MAX_RATING - MapReviewFilters.MIN_RATING - 1,
            colors = SliderDefaults.colors(
                thumbColor = colors.rating,
                activeTrackColor = colors.rating,
                inactiveTrackColor = colors.ratingTrack,
                activeTickColor = colors.rating,
                inactiveTickColor = colors.ratingTrack
            ),
            modifier = Modifier.testTag("map_filter_rating")
        )

        // Categoría: varias a la vez; sin ninguna seleccionada se muestran todas.
        if (categoryOptions.isNotEmpty()) {
            Spacer(modifier = Modifier.height(14.dp))
            FilterLabel(R.string.map_category_filter_label)
            Spacer(modifier = Modifier.height(7.dp))
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                FilterChip(
                    R.string.map_filter_category_all,
                    selected = filters.categoryIds.isEmpty(),
                    onClick = { onFiltersChange(filters.copy(categoryIds = emptySet())) }
                )
                categoryOptions.forEach { category ->
                    val selected = category.id in filters.categoryIds
                    FilterChip(
                        R.string.map_filter_category_all,
                        text = category.name,
                        selected = selected,
                        onClick = {
                            val ids = if (selected) {
                                filters.categoryIds - category.id
                            } else {
                                filters.categoryIds + category.id
                            }
                            onFiltersChange(filters.copy(categoryIds = ids))
                        },
                        modifier = Modifier.testTag("map_filter_category_${category.id}")
                    )
                }
            }
        }

        // Personas seguidas.
        Spacer(modifier = Modifier.height(14.dp))
        FilterChip(
            R.string.map_filter_following,
            selected = filters.onlyFollowing,
            onClick = { onFiltersChange(filters.copy(onlyFollowing = !filters.onlyFollowing)) },
            modifier = Modifier.testTag("map_filter_following")
        )
    }
}

/** Muestra la etiqueta de un filtro con su valor actual alineado a la derecha. */
@Composable
private fun FilterValueRow(
    labelResId: Int,
    value: String
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically
    ) {
        FilterLabel(labelResId, Modifier.weight(1f))
        Text(
            text = value,
            color = LocalDevicersColors.current.textPrimary,
            style = SearchControlText,
            fontWeight = FontWeight.Bold
        )
    }
}

/** Vista previa del panel con algunos filtros activos. */
@Preview(showBackground = true)
@Composable
fun MapFilterPanelPreview() {
    DevicersAppTheme {
        MapFilterPanel(
            filters = MapReviewFilters(maxAgeHours = 6, minRating = 3, categoryIds = setOf(2)),
            categoryOptions = listOf(
                MapCategoryOption(2, "Celulares"),
                MapCategoryOption(4, "Computadores")
            ),
            onFiltersChange = {},
            onClearFilters = {},
            modifier = Modifier.padding(16.dp)
        )
    }
}
