package com.example.devicersapp.ui.screens.edit_profile.components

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
import com.example.devicersapp.ui.screens.edit_profile.EditProfileState
import com.example.devicersapp.ui.utils.adaptive.AppWindowSize
import com.example.devicersapp.ui.theme.DevicersAppTheme
import com.example.devicersapp.ui.utils.loading.SkeletonBlock

/** Reserva la foto, los tres campos y las acciones mientras se carga el perfil editable. */
@Composable
fun EditProfileSkeleton(
    modifier: Modifier = Modifier,
    state: EditProfileState = EditProfileState()
) {
    val description = stringResource(R.string.screen_loading)
    LazyColumn(
        modifier = modifier.fillMaxSize().semantics { contentDescription = description },
        contentPadding = PaddingValues(
            horizontal = if (state.windowSize == AppWindowSize.Compact) 20.dp else 0.dp,
            vertical = 24.dp
        ),
        verticalArrangement = Arrangement.spacedBy(20.dp)
    ) {
        item {
            Box(
                Modifier.fillMaxWidth(),
                contentAlignment = Alignment.Center
            ) {
                SkeletonBlock(
                    Modifier.size(104.dp),
                    CircleShape
                )
            }
        }
        items(3) { index ->
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                SkeletonBlock(Modifier.width(110.dp).height(14.dp))
                SkeletonBlock(Modifier.fillMaxWidth().height(if (index == 1) 120.dp else 56.dp))
            }
        }
        item {
            Column(
                Modifier.fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(20.dp)
            ) {
                SkeletonBlock(
                    Modifier.fillMaxWidth().height(48.dp),
                    RoundedCornerShape(12.dp)
                )
                SkeletonBlock(Modifier.width(100.dp).height(16.dp))
            }
        }
    }
}

/** Previsualiza el formulario de carga sin datos personales ni llamadas remotas. */
@Preview(showBackground = true)
@Preview(
    showBackground = true,
    uiMode = android.content.res.Configuration.UI_MODE_NIGHT_YES
)
@Composable
private fun EditProfileSkeletonPreview() {
    DevicersAppTheme { EditProfileSkeleton() }
}
