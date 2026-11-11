package com.example.devicersapp.ui.screens.own_profile.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.example.devicersapp.R
import com.example.devicersapp.ui.screens.own_profile.OwnProfileState
import com.example.devicersapp.ui.utils.adaptive.AppWindowSize
import com.example.devicersapp.ui.theme.DevicersAppTheme
import com.example.devicersapp.ui.theme.LocalDevicersColors
import com.example.devicersapp.ui.utils.loading.SkeletonBlock
import com.example.devicersapp.ui.utils.tabs.SectionTabsRow

/**
 * Anticipa la identidad y la cuadrícula del perfil mientras se consultan sus datos.
 * @param state Estado compartido con el contenido real para reproducir columnas y márgenes.
 * @param onSavedClick Acción para abrir los guardados aun durante la carga.
 * @param modifier Modificador aplicado al contenedor de la estructura de carga.
 */
@Composable
fun OwnProfileSkeleton(
    onSavedClick: () -> Unit,
    modifier: Modifier = Modifier,
    state: OwnProfileState = OwnProfileState()
) {
    val colors = LocalDevicersColors.current
    val description = stringResource(R.string.screen_loading)
    LazyVerticalGrid(
        columns = GridCells.Fixed(state.reviewColumnCount),
        modifier = modifier
            .fillMaxSize()
            .padding(horizontal = if (state.windowSize == AppWindowSize.Large) 0.dp else 20.dp)
            .semantics { contentDescription = description },
        contentPadding = PaddingValues(
            top = 16.dp,
            bottom = 110.dp
        ),
        horizontalArrangement = Arrangement.spacedBy(14.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item(span = { GridItemSpan(maxLineSpan) }) {
            Column(
                Modifier.fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                SkeletonBlock(
                    Modifier.size(84.dp),
                    CircleShape
                )
                SkeletonBlock(Modifier.fillMaxWidth(0.55f).height(18.dp))
                Row(
                    Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceEvenly
                ) {
                    repeat(3) {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            SkeletonBlock(Modifier.width(40.dp).height(20.dp))
                            SkeletonBlock(Modifier.width(72.dp).height(12.dp))
                        }
                    }
                }
                SkeletonBlock(
                    Modifier
                        .padding(horizontal = state.editButtonHorizontalPadding)
                        .fillMaxWidth()
                        .height(48.dp),
                    RoundedCornerShape(12.dp)
                )
                SkeletonBlock(Modifier.fillMaxWidth().height(14.dp))
                SkeletonBlock(Modifier.fillMaxWidth(0.7f).height(14.dp).align(Alignment.Start))
                SectionTabsRow(
                    startLabelResId = R.string.profile_reviews,
                    endLabelResId = R.string.profile_saved,
                    isStartSelected = true,
                    onStartClick = {},
                    onEndClick = onSavedClick,
                    selectedColor = colors.primaryText
                )
            }
        }
        // Tres filas completas en cada tamaño: dos, tres o cuatro tarjetas por fila.
        items(state.reviewColumnCount * 3) {
            Column(
                modifier = Modifier.fillMaxWidth().background(
                    colors.surface,
                    RoundedCornerShape(16.dp)
                ).padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                SkeletonBlock(
                    Modifier.size(58.dp),
                    RoundedCornerShape(12.dp)
                )
                SkeletonBlock(Modifier.fillMaxWidth().height(16.dp))
                SkeletonBlock(Modifier.width(90.dp).height(16.dp))
            }
        }
    }
}

/** Muestra la estructura de carga sin depender del backend, en ambos temas. */
@Preview(
    showBackground = true,
    heightDp = 900
)
@Preview(
    showBackground = true,
    heightDp = 900,
    uiMode = android.content.res.Configuration.UI_MODE_NIGHT_YES
)
@Composable
fun OwnProfileSkeletonPreview() {
    DevicersAppTheme {
        Box(Modifier.fillMaxSize().background(LocalDevicersColors.current.background)) {
            OwnProfileSkeleton(onSavedClick = {})
        }
    }
}
