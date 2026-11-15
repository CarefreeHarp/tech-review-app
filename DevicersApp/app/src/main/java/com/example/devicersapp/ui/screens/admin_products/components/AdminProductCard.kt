package com.example.devicersapp.ui.screens.admin_products.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import coil3.compose.AsyncImage
import com.example.devicersapp.R
import com.example.devicersapp.ui.models.ProductInfo
import com.example.devicersapp.ui.theme.CardMetadataText
import com.example.devicersapp.ui.theme.DevicersAppTheme
import com.example.devicersapp.ui.theme.LocalDevicersColors
import com.example.devicersapp.ui.utils.images.localImageResIdFor

/**
 * Tarjeta de un producto del catálogo con su estado y las acciones de edición y activación.
 *
 * @param product Producto que se muestra.
 * @param processing Indica que su estado se está cambiando; bloquea las acciones.
 * @param onEditClick Acción solicitada al editar el producto.
 * @param onToggleActiveClick Acción solicitada al desactivarlo o reactivarlo.
 * @param modifier Modificador aplicado a la tarjeta.
 */
@Composable
fun AdminProductCard(
    product: ProductInfo,
    processing: Boolean,
    onEditClick: () -> Unit,
    onToggleActiveClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = LocalDevicersColors.current

    Row(
        modifier = modifier
            .fillMaxWidth()
            .background(
                color = colors.surface,
                shape = RoundedCornerShape(18.dp)
            )
            .padding(16.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        // Algunos artículos guardan el nombre de un drawable local en lugar de una URL.
        AsyncImage(
            model = localImageResIdFor(product.imageUrl) ?: product.imageUrl,
            contentDescription = product.name,
            placeholder = painterResource(R.drawable.logo_icono_claro),
            error = painterResource(R.drawable.logo_icono_claro),
            modifier = Modifier
                .size(62.dp)
                .clip(RoundedCornerShape(14.dp)),
            contentScale = ContentScale.Fit
        )

        Spacer(modifier = Modifier.width(14.dp))

        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = product.name,
                color = colors.textPrimary,
                style = MaterialTheme.typography.titleMedium,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = stringResource(R.string.admin_request_details, product.brandName, product.categoryName),
                color = colors.textSecondary,
                style = CardMetadataText,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            // Un producto inactivo se distingue con el color de error, sin depender solo del texto.
            Text(
                text = stringResource(
                    if (product.isActive) R.string.admin_product_active else R.string.admin_product_inactive
                ),
                color = if (product.isActive) colors.textSecondary else colors.error,
                style = CardMetadataText
            )
            Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                TextButton(
                    onClick = onEditClick,
                    enabled = !processing,
                    colors = ButtonDefaults.textButtonColors(
                        contentColor = colors.primaryText,
                        disabledContentColor = colors.textSecondary
                    )
                ) {
                    Text(
                        text = stringResource(R.string.admin_product_edit),
                        style = MaterialTheme.typography.labelLarge
                    )
                }
                TextButton(
                    onClick = onToggleActiveClick,
                    enabled = !processing,
                    colors = ButtonDefaults.textButtonColors(
                        contentColor = if (product.isActive) colors.error else colors.primaryText,
                        disabledContentColor = colors.textSecondary
                    )
                ) {
                    Text(
                        text = stringResource(
                            if (product.isActive) R.string.admin_product_deactivate else R.string.admin_product_reactivate
                        ),
                        style = MaterialTheme.typography.labelLarge
                    )
                }
            }
        }
    }
}

/** Muestra un producto inactivo de ejemplo, el caso que cambia más elementos de la tarjeta. */
@Composable
@Preview(showBackground = true)
fun AdminProductCardPreview() {
    DevicersAppTheme {
        AdminProductCard(
            product = ProductInfo(
                id = 1,
                categoryId = 1,
                brandId = null,
                name = "WH-1000XM5",
                model = "XM5",
                description = null,
                imageUrl = null,
                releaseDate = "2026-04-12",
                specifications = null,
                isActive = false,
                createdAt = "2026-11-12T10:00:00Z",
                updatedAt = "2026-11-12T10:00:00Z",
                brandName = "Sony",
                categoryName = "Audio"
            ),
            processing = false,
            onEditClick = {},
            onToggleActiveClick = {},
            modifier = Modifier.padding(16.dp)
        )
    }
}
