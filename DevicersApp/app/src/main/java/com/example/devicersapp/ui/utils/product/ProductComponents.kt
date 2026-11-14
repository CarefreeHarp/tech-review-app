package com.example.devicersapp.ui.utils.product

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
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
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import coil3.compose.AsyncImage
import com.example.devicersapp.R
import com.example.devicersapp.ui.theme.CardMetadataText
import com.example.devicersapp.ui.theme.DevicersAppTheme
import com.example.devicersapp.ui.theme.LocalDevicersColors

/**
 * Permite adjuntar, cambiar o quitar la fotografía de un producto.
 *
 * Sin imagen muestra el área para subirla; con imagen muestra su vista previa y las acciones para
 * reemplazarla o quitarla. No guarda la selección: la pantalla recibe los eventos y decide qué hacer.
 *
 * @param imageModel Imagen que se previsualiza, o `null` si todavía no hay ninguna. Es `Any?` porque
 * Coil acepta tanto el `Uri` local recién elegido como la URL remota o el drawable de una foto guardada.
 * @param onUploadClick Acción solicitada al elegir o cambiar la fotografía.
 * @param modifier Modificador aplicado al contenedor del componente.
 * @param enabled Permite bloquear las acciones mientras se envía el formulario.
 * @param onRemoveClick Acción solicitada al quitar la fotografía; `null` oculta esa opción.
 */
@Composable
fun ProductPhotoUploader(
    imageModel: Any?,
    onUploadClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    onRemoveClick: (() -> Unit)? = null
) {
    val colors = LocalDevicersColors.current
    // El color deshabilitado indica que la foto no se puede cambiar mientras se envía el formulario.
    val actionColors = ButtonDefaults.textButtonColors(
        contentColor = colors.primaryText,
        disabledContentColor = colors.textSecondary
    )

    if (imageModel == null) {
        Column(
            modifier = modifier
                .fillMaxWidth()
                .height(140.dp)
                .background(
                    colors.surface,
                    RoundedCornerShape(16.dp)
                )
                .clickable(
                    enabled = enabled,
                    onClick = onUploadClick
                ),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            // El círculo claro con el signo de acción invita a tocar toda el área.
            Box(
                modifier = Modifier
                    .size(52.dp)
                    .background(
                        colors.background,
                        CircleShape
                    ),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    painter = painterResource(R.drawable.create_review_icon),
                    contentDescription = stringResource(R.string.request_product_add_photo),
                    modifier = Modifier.size(22.dp),
                    tint = colors.primaryText
                )
            }

            Spacer(modifier = Modifier.height(14.dp))

            Text(
                text = stringResource(R.string.request_product_upload),
                color = colors.textPrimary,
                style = MaterialTheme.typography.titleSmall
            )

            Spacer(modifier = Modifier.height(3.dp))

            Text(
                text = stringResource(R.string.request_product_upload_hint),
                color = colors.textSecondary,
                style = CardMetadataText
            )
        }
    } else {
        Column(modifier = modifier.fillMaxWidth()) {
            AsyncImage(
                model = imageModel,
                contentDescription = stringResource(R.string.request_product_photo),
                placeholder = painterResource(R.drawable.logo_icono_claro),
                error = painterResource(R.drawable.logo_icono_claro),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(180.dp)
                    .clip(RoundedCornerShape(16.dp))
                    .background(colors.surface),
                contentScale = ContentScale.Crop
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                TextButton(
                    onClick = onUploadClick,
                    enabled = enabled,
                    colors = actionColors
                ) {
                    Text(
                        text = stringResource(R.string.product_photo_change),
                        style = MaterialTheme.typography.labelLarge
                    )
                }

                onRemoveClick?.let { remove ->
                    TextButton(
                        onClick = remove,
                        enabled = enabled,
                        colors = actionColors.copy(contentColor = colors.error)
                    ) {
                        Text(
                            text = stringResource(R.string.product_photo_remove),
                            style = MaterialTheme.typography.labelLarge
                        )
                    }
                }
            }
        }
    }
}

/** Muestra el área vacía para adjuntar la fotografía del producto. */
@Composable
@Preview(showBackground = true)
fun ProductPhotoUploaderPreview() {
    DevicersAppTheme {
        ProductPhotoUploader(
            imageModel = null,
            onUploadClick = {},
            modifier = Modifier.padding(16.dp)
        )
    }
}

/** Muestra la vista previa de una fotografía ya elegida junto con sus acciones. */
@Composable
@Preview(showBackground = true)
fun ProductPhotoUploaderSelectedPreview() {
    DevicersAppTheme {
        ProductPhotoUploader(
            imageModel = R.drawable.device_00,
            onUploadClick = {},
            onRemoveClick = {},
            modifier = Modifier.padding(16.dp)
        )
    }
}
