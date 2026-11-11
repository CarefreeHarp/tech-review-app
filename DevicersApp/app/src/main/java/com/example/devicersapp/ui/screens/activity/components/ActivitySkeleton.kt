package com.example.devicersapp.ui.screens.activity.components

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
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
import com.example.devicersapp.ui.screens.activity.ActivityState
import com.example.devicersapp.ui.utils.adaptive.AppWindowSize
import com.example.devicersapp.ui.theme.DevicersAppTheme
import com.example.devicersapp.ui.utils.loading.SkeletonBlock
import androidx.compose.material3.Surface
import com.example.devicersapp.ui.theme.LocalDevicersColors

/** Reserva las secciones, avatares y descripciones de actividad mientras llega la consulta. */
@Composable
fun ActivitySkeleton(
    modifier: Modifier = Modifier,
    state: ActivityState = ActivityState()
) {
    val scale = state.cardScale
    val description = stringResource(R.string.screen_loading)
    val colors = LocalDevicersColors.current
    LazyColumn(
        modifier = modifier.fillMaxSize().semantics { contentDescription = description },
        contentPadding = PaddingValues(
            start = if (state.windowSize == AppWindowSize.Compact) 20.dp else 0.dp,
            top = 20.dp,
            end = if (state.windowSize == AppWindowSize.Compact) 20.dp else 0.dp,
            bottom = 110.dp
        ),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        item { SkeletonBlock(Modifier.width(120.dp).height(18.dp)) }
        items(5) {
            Surface(
                color = colors.surface,
                shape = RoundedCornerShape((18.dp * scale))
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(
                        horizontal = 16.dp * scale,
                        vertical = 18.dp * scale
                    ),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy((16.dp * scale))
                ) {
                    SkeletonBlock(
                        Modifier.size(62.dp * scale),
                        CircleShape
                    )
                    Column(
                        Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy((8.dp * scale))
                    ) {
                        SkeletonBlock(Modifier.fillMaxWidth(0.65f).height((16.dp * scale)))
                        SkeletonBlock(Modifier.fillMaxWidth().height((14.dp * scale)))
                        SkeletonBlock(Modifier.fillMaxWidth(0.5f).height((12.dp * scale)))
                    }
                }
            }
        }
    }
}

/** Permite revisar la carga de actividad con ambas paletas sin consultar el backend. */
@Preview(showBackground = true)
@Preview(
    showBackground = true,
    uiMode = android.content.res.Configuration.UI_MODE_NIGHT_YES
)
@Composable
private fun ActivitySkeletonPreview() {
    DevicersAppTheme { ActivitySkeleton() }
}
