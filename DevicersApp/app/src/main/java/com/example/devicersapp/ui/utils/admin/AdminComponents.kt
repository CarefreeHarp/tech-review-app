package com.example.devicersapp.ui.utils.admin

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.example.devicersapp.ui.theme.DevicersAppTheme
import com.example.devicersapp.ui.utils.loading.SkeletonBlock

/**
 * Silueta de carga que comparten las pantallas de administración, que muestran tarjetas en lista.
 *
 * @param modifier Modificador aplicado al contenedor de las siluetas.
 */
@Composable
fun AdminListSkeleton(modifier: Modifier = Modifier) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(20.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // Cuatro tarjetas bastan para ocupar la pantalla sin sugerir una cantidad real de resultados.
        repeat(4) {
            SkeletonBlock(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(96.dp),
                shape = RoundedCornerShape(18.dp)
            )
        }
    }
}

/** Muestra la silueta de carga de las listas de administración. */
@Composable
@Preview(showBackground = true)
fun AdminListSkeletonPreview() {
    DevicersAppTheme {
        AdminListSkeleton()
    }
}
