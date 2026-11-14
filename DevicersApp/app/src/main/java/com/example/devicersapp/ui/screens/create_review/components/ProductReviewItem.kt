package com.example.devicersapp.ui.screens.create_review.components

import androidx.annotation.StringRes
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import coil3.compose.AsyncImage
import com.example.devicersapp.ui.utils.images.localImageResIdFor
import com.example.devicersapp.R
import com.example.devicersapp.ui.models.ProductInfo
import com.example.devicersapp.ui.theme.CardMetadataText
import com.example.devicersapp.ui.theme.LocalDevicersColors
import com.example.devicersapp.ui.theme.SearchControlText
import com.example.devicersapp.ui.theme.DevicersAppTheme
import com.example.devicersapp.ui.utils.form.FormError
import com.example.devicersapp.ui.utils.form.errorShake

/**
 * Muestra un producto sugerido y el aviso de elegibilidad debajo del botón.
 *
 * @param product Artículo mostrado en la lista.
 * @param onRateClick Solicita comprobar si se puede reseñar el artículo.
 * @param enabled Habilita la selección cuando no hay otra consulta en curso.
 * @param errorResId Mensaje de error correspondiente a este artículo, si existe.
 * @param modifier Modificador aplicado al contenedor de la tarjeta.
 */
@Composable
fun ProductReviewItem(
    product: ProductInfo,
    onRateClick: () -> Unit,
    enabled: Boolean = true,
    @StringRes errorResId: Int? = null,
    modifier: Modifier = Modifier
) {
    val colors = LocalDevicersColors.current

    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(vertical = 12.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {

            AsyncImage(
                model = localImageResIdFor(product.imageUrl) ?: product.imageUrl,
                contentDescription = product.name,
                placeholder = painterResource(R.drawable.logo_icono_claro),
                error = painterResource(R.drawable.logo_icono_claro),
                modifier = Modifier
                    .size(58.dp)
                    .clip(RoundedCornerShape(14.dp)),
                contentScale = ContentScale.Fit
            )

            Spacer(
                modifier = Modifier.width(14.dp)
            )

            Column(
                modifier = Modifier.weight(1f)
            ) {

                Text(
                    text = product.name,
                    color = colors.textPrimary,
                    style = MaterialTheme.typography.titleSmall,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )

                Spacer(
                    modifier = Modifier.height(3.dp)
                )

                Text(
                    text = product.model.orEmpty(),
                    color = colors.textSecondary,
                    style = CardMetadataText,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            Spacer(
                modifier = Modifier.width(12.dp)
            )

            Button(
                onClick = onRateClick,
                enabled = enabled,
                modifier = Modifier
                    .height(40.dp)
                    .errorShake(errorResId != null),
                shape = RoundedCornerShape(percent = 50),
                colors = ButtonDefaults.buttonColors(
                    containerColor = colors.primary,
                    contentColor = colors.textOnPrimary
                ),
                contentPadding = PaddingValues(horizontal = 22.dp)
            ) {
                Text(
                    text = stringResource(R.string.create_review_rate),
                    style = SearchControlText,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1
                )
            }
        }
        if (errorResId != null) {
            Spacer(modifier = Modifier.height(12.dp))
            FormError(messages = listOf(stringResource(errorResId)))
        }
    }
}

/** Muestra un producto sugerido y el aviso de una reseña existente. */
@Preview(showBackground = true)
@Composable
fun ProductReviewItemPreview() {
    DevicersAppTheme {
        ProductReviewItem(
            product = ProductInfo(
                id = 1,
                categoryId = 1,
                brandId = null,
                name = stringResource(R.string.product_title),
                model = null,
                description = null,
                imageUrl = null,
                releaseDate = null,
                specifications = null,
                isActive = true,
                createdAt = "",
                updatedAt = ""
            ),
            onRateClick = {},
            errorResId = R.string.review_already_exists
        )
    }
}
