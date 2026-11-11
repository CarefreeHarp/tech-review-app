package com.example.devicersapp.ui.screens.follow_list.components

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.example.devicersapp.R
import com.example.devicersapp.ui.screens.follow_list.FollowListState
import com.example.devicersapp.ui.theme.DevicersAppTheme
import com.example.devicersapp.ui.utils.loading.SkeletonBlock
import androidx.compose.material3.Surface
import com.example.devicersapp.ui.theme.LocalDevicersColors

/** Reserva las filas de seguidores o seguidos sin ocultar las pestañas de la pantalla. */
@Composable
fun FollowListSkeleton(
    modifier: Modifier = Modifier,
    state: FollowListState = FollowListState()
) {
    val scale = state.cardScale
    val description = stringResource(R.string.screen_loading)
    val colors = LocalDevicersColors.current
    LazyColumn(
        modifier = modifier.fillMaxSize().semantics { contentDescription = description },
        verticalArrangement = Arrangement.spacedBy(12.dp * scale)
    ) {
        items(6) {
            Surface(
                color = colors.surface,
                shape = RoundedCornerShape(16.dp * scale)
            ) {
                Row(
                    Modifier.fillMaxWidth().padding(16.dp * scale),
                    horizontalArrangement = Arrangement.spacedBy(14.dp * scale)
                ) {
                    SkeletonBlock(
                        Modifier.size(48.dp * scale),
                        CircleShape
                    )
                    Column(
                        Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(8.dp * scale)
                    ) {
                        SkeletonBlock(Modifier.fillMaxWidth(0.6f).height(16.dp * scale))
                        SkeletonBlock(Modifier.fillMaxWidth().height(14.dp * scale))
                    }
                }
            }
        }
    }
}

/** Previsualiza las siluetas de usuarios en los dos temas de la aplicación. */
@Preview(showBackground = true)
@Preview(
    showBackground = true,
    uiMode = android.content.res.Configuration.UI_MODE_NIGHT_YES
)
@Composable
private fun FollowListSkeletonPreview() {
    DevicersAppTheme { FollowListSkeleton() }
}
