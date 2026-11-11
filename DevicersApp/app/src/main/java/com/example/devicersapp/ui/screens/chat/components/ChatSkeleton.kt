package com.example.devicersapp.ui.screens.chat.components

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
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

/** Reserva burbujas de ambos remitentes y el separador diario mientras llega la conversación. */
@Composable
fun ChatSkeleton(modifier: Modifier = Modifier) {
    val description = stringResource(R.string.screen_loading)
    val colors = LocalDevicersColors.current
    LazyColumn(
        modifier = modifier.fillMaxSize().semantics { contentDescription = description },
        reverseLayout = true,
        contentPadding = PaddingValues(
            horizontal = 16.dp,
            vertical = 12.dp
        ),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        items(6) { index ->
            Box(Modifier.fillMaxWidth()) {
                Surface(
                    // La burbuja real limita su anchura a 300 dp incluso en tablets.
                    modifier = Modifier.widthIn(max = 300.dp)
                        .fillMaxWidth(if (index % 3 == 0) 0.65f else 0.5f)
                        .align(if (index % 2 == 0) Alignment.CenterEnd else Alignment.CenterStart),
                    color = colors.surface,
                    shape = RoundedCornerShape(18.dp)
                ) {
                    Column(
                        Modifier.padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        SkeletonBlock(Modifier.fillMaxWidth().height(14.dp))
                        if (index % 3 == 0) SkeletonBlock(Modifier.fillMaxWidth(0.7f).height(14.dp))
                        SkeletonBlock(Modifier.width(40.dp).height(10.dp))
                    }
                }
            }
        }
        item {
            Box(
                Modifier.fillMaxWidth().padding(vertical = 8.dp),
                contentAlignment = Alignment.Center
            ) {
                SkeletonBlock(Modifier.width(90.dp).height(12.dp))
            }
        }
    }
}

/** Muestra la distribución de burbujas pendientes sin mensajes ficticios ni servicios remotos. */
@Preview(showBackground = true)
@Preview(
    showBackground = true,
    uiMode = android.content.res.Configuration.UI_MODE_NIGHT_YES
)
@Composable
private fun ChatSkeletonPreview() {
    DevicersAppTheme { ChatSkeleton() }
}
