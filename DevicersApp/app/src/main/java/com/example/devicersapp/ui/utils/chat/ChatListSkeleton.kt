package com.example.devicersapp.ui.utils.chat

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
import com.example.devicersapp.ui.theme.DevicersAppTheme
import com.example.devicersapp.ui.utils.loading.SkeletonBlock
import androidx.compose.material3.Surface
import com.example.devicersapp.ui.theme.LocalDevicersColors

/**
 * Reserva las conversaciones de la lista y del panel de compartir con el estilo de carga de Home.
 * @param modifier Tamaño y posición que decide el contenedor anfitrión.
 * @param contentPadding Espacio de la lista, incluida la barra inferior cuando corresponde.
 */
@Composable
fun ChatListSkeleton(
    modifier: Modifier = Modifier,
    contentPadding: PaddingValues = PaddingValues(bottom = 12.dp)
) {
    val description = stringResource(R.string.screen_loading)
    val colors = LocalDevicersColors.current
    LazyColumn(
        modifier = modifier.fillMaxWidth().semantics { contentDescription = description },
        contentPadding = contentPadding,
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        items(5) {
            Surface(
                color = colors.surface,
                shape = RoundedCornerShape(18.dp)
            ) {
                Row(
                    Modifier.fillMaxWidth().padding(16.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    SkeletonBlock(
                        Modifier.size(52.dp),
                        CircleShape
                    )
                    Column(
                        Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        SkeletonBlock(Modifier.fillMaxWidth(0.6f).height(16.dp))
                        SkeletonBlock(Modifier.fillMaxWidth(0.85f).height(14.dp))
                    }
                }
            }
        }
    }
}

/** Comprueba el componente compartido sin iniciar listeners ni cargar perfiles. */
@Preview(showBackground = true)
@Preview(
    showBackground = true,
    uiMode = android.content.res.Configuration.UI_MODE_NIGHT_YES
)
@Composable
private fun ChatListSkeletonPreview() {
    DevicersAppTheme { ChatListSkeleton() }
}
