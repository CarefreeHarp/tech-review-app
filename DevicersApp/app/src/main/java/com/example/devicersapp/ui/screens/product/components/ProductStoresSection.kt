package com.example.devicersapp.ui.screens.product.components

import android.net.Uri
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.example.devicersapp.R
import com.example.devicersapp.ui.models.ArticleStoreInfo
import com.example.devicersapp.ui.theme.CardMetadataText
import com.example.devicersapp.ui.theme.DevicersAppTheme
import com.example.devicersapp.ui.theme.LocalDevicersColors

/**
 * Lista las tiendas donde se vende el producto, cada una con un botón que abre su página.
 * Se prefiere el enlace directo al producto y, si no existe, la página principal de la tienda.
 * Las tiendas sin ningún enlace no se muestran, y sin tiendas la sección completa se omite.
 *
 * @param stores Tiendas asociadas al producto.
 * @param onStoreClick Acción solicitada con la dirección que se debe abrir.
 * @param modifier Modificador aplicado a la sección.
 */
@Composable
fun ProductStoresSection(
    stores: List<ArticleStoreInfo>,
    onStoreClick: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val linkedStores = stores.mapNotNull { store ->
        val url = store.productUrl?.takeIf { it.isNotBlank() } ?: store.websiteUrl?.takeIf { it.isNotBlank() }
        url?.let { store to it }
    }
    if (linkedStores.isEmpty()) return
    val colors = LocalDevicersColors.current

    Column(
        modifier = modifier
            .fillMaxWidth()
            .testTag("product_stores"),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Text(
            text = stringResource(R.string.product_stores_title),
            style = MaterialTheme.typography.titleMedium,
            color = colors.textPrimary
        )
        // Pocas tiendas por producto: una columna simple basta dentro de la lista de la pantalla.
        linkedStores.forEach { (store, url) ->
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(colors.surface, RoundedCornerShape(16.dp))
                    .padding(horizontal = 16.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = store.name ?: Uri.parse(url).host.orEmpty(),
                        style = MaterialTheme.typography.titleSmall,
                        color = colors.textPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    // El dominio deja ver a dónde lleva el botón antes de salir de la app.
                    Uri.parse(url).host?.let { host ->
                        Text(
                            text = host,
                            style = CardMetadataText,
                            color = colors.textSecondary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
                OutlinedButton(
                    onClick = { onStoreClick(url) },
                    shape = RoundedCornerShape(12.dp),
                    border = BorderStroke(1.dp, colors.primaryText),
                    modifier = Modifier.testTag("product_store_${store.storeId}")
                ) {
                    Text(
                        text = stringResource(R.string.product_store_open),
                        color = colors.primaryText,
                        style = MaterialTheme.typography.labelLarge
                    )
                }
            }
        }
    }
}

/** Muestra la sección con una tienda que tiene enlace directo al producto. */
@Preview(showBackground = true)
@Composable
fun ProductStoresSectionPreview() {
    DevicersAppTheme {
        ProductStoresSection(
            stores = listOf(
                ArticleStoreInfo(
                    storeId = 1,
                    name = stringResource(R.string.product_stores_title),
                    websiteUrl = "https://tienda.example.com",
                    productUrl = "https://tienda.example.com/producto"
                )
            ),
            onStoreClick = {},
            modifier = Modifier.padding(16.dp)
        )
    }
}
