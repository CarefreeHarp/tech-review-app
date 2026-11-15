package com.example.devicersapp.ui.screens.admin_panel.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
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
import com.example.devicersapp.ui.models.ProductRequestInfo
import com.example.devicersapp.ui.theme.CardMetadataText
import com.example.devicersapp.ui.theme.DevicersAppTheme
import com.example.devicersapp.ui.theme.LocalDevicersColors

/**
 * Tarjeta de una solicitud de producto pendiente, con su foto, sus datos y las acciones del administrador.
 *
 * @param request Solicitud que se muestra.
 * @param processing Indica que la solicitud se está resolviendo; bloquea sus acciones.
 * @param onApproveClick Acción solicitada al aprobarla, que abre el formulario con sus datos precargados.
 * @param onRejectClick Acción solicitada al rechazarla.
 * @param modifier Modificador aplicado a la tarjeta.
 */
@Composable
fun AdminRequestCard(
    request: ProductRequestInfo,
    processing: Boolean,
    onApproveClick: () -> Unit,
    onRejectClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = LocalDevicersColors.current
    val brand = request.brand?.takeIf { it.isNotBlank() } ?: stringResource(R.string.admin_request_no_brand)
    val category = request.category?.takeIf { it.isNotBlank() } ?: stringResource(R.string.admin_request_no_category)

    Column(
        modifier = modifier
            .fillMaxWidth()
            .background(
                color = colors.surface,
                shape = RoundedCornerShape(18.dp)
            )
            .padding(16.dp)
    ) {
        // La foto es opcional: sin ella la tarjeta solo muestra los datos escritos.
        if (!request.imageUrl.isNullOrBlank()) {
            AsyncImage(
                model = request.imageUrl,
                contentDescription = request.productName,
                placeholder = painterResource(R.drawable.logo_icono_claro),
                error = painterResource(R.drawable.logo_icono_claro),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(160.dp)
                    .clip(RoundedCornerShape(14.dp)),
                contentScale = ContentScale.Crop
            )
            Spacer(modifier = Modifier.height(12.dp))
        }

        Text(
            text = request.productName,
            color = colors.textPrimary,
            style = MaterialTheme.typography.titleMedium,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis
        )
        Spacer(modifier = Modifier.height(2.dp))
        Text(
            text = stringResource(R.string.admin_request_details, brand, category),
            color = colors.textSecondary,
            style = CardMetadataText
        )
        if (!request.releaseDate.isNullOrBlank()) {
            Text(
                text = request.releaseDate,
                color = colors.textSecondary,
                style = CardMetadataText
            )
        }

        Spacer(modifier = Modifier.height(12.dp))
        Row(
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Button(
                onClick = onApproveClick,
                enabled = !processing,
                shape = RoundedCornerShape(12.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = colors.primary,
                    contentColor = colors.textOnPrimary,
                    disabledContainerColor = colors.border,
                    disabledContentColor = colors.textSecondary
                )
            ) {
                Text(
                    text = stringResource(R.string.admin_request_approve),
                    style = MaterialTheme.typography.labelLarge
                )
            }
            TextButton(
                onClick = onRejectClick,
                enabled = !processing,
                colors = ButtonDefaults.textButtonColors(
                    contentColor = colors.error,
                    disabledContentColor = colors.textSecondary
                )
            ) {
                Text(
                    text = stringResource(R.string.admin_request_reject),
                    style = MaterialTheme.typography.labelLarge
                )
            }
        }
    }
}

/** Muestra una solicitud pendiente de ejemplo. */
@Composable
@Preview(showBackground = true)
fun AdminRequestCardPreview() {
    DevicersAppTheme {
        AdminRequestCard(
            request = ProductRequestInfo(
                id = "ejemplo",
                userId = 1,
                productName = "WH-1000XM5",
                imageUrl = null,
                category = "Audio",
                brand = "Sony",
                releaseDate = "12 / 04 / 2026",
                status = "pending",
                createdAt = "2026-11-12T10:00:00Z"
            ),
            processing = false,
            onApproveClick = {},
            onRejectClick = {},
            modifier = Modifier.padding(16.dp)
        )
    }
}
