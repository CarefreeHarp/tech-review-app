package com.example.devicersapp.ui.screens.product_form.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.example.devicersapp.R
import com.example.devicersapp.ui.models.CategoryInfo
import com.example.devicersapp.ui.theme.DevicersAppTheme
import com.example.devicersapp.ui.utils.navigation.FilterChip

/**
 * Muestra las categorías del catálogo y marca la elegida para el producto.
 *
 * @param categories Categorías que se pueden elegir.
 * @param selectedCategoryId Categoría seleccionada, o null si todavía no se eligió ninguna.
 * @param onCategorySelected Acción solicitada al elegir una categoría; recibe su identificador.
 * @param modifier Modificador aplicado a la fila.
 */
@Composable
fun ProductCategorySelector(
    categories: List<CategoryInfo>,
    selectedCategoryId: Int?,
    onCategorySelected: (Int) -> Unit,
    modifier: Modifier = Modifier
) {
    LazyRow(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        items(
            categories,
            key = { it.id }
        ) { category ->
            // Reutiliza el chip compartido; el texto llega de la base de datos, así que no usa un recurso.
            FilterChip(
                textResId = R.string.all,
                text = category.name,
                selected = category.id == selectedCategoryId,
                onClick = { onCategorySelected(category.id) }
            )
        }
    }
}

/** Muestra las categorías con una seleccionada. */
@Composable
@Preview(showBackground = true)
fun ProductCategorySelectorPreview() {
    DevicersAppTheme {
        ProductCategorySelector(
            categories = listOf(
                CategoryInfo(1, null, "Audio", null),
                CategoryInfo(2, null, "Celulares", null),
                CategoryInfo(3, null, "Computadores", null)
            ),
            selectedCategoryId = 2,
            onCategorySelected = {},
            modifier = Modifier.padding(16.dp)
        )
    }
}
