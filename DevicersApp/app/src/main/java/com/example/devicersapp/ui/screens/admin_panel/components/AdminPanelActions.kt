package com.example.devicersapp.ui.screens.admin_panel.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.example.devicersapp.R
import com.example.devicersapp.ui.theme.DevicersAppTheme
import com.example.devicersapp.ui.theme.LocalDevicersColors

/**
 * Accesos del panel de administración: agregar un producto nuevo o gestionar los existentes.
 *
 * @param onAddProductClick Acción solicitada al agregar un producto.
 * @param onManageProductsClick Acción solicitada al gestionar el catálogo.
 * @param modifier Modificador aplicado a la fila de accesos.
 */
@Composable
fun AdminPanelActions(
    onAddProductClick: () -> Unit,
    onManageProductsClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = LocalDevicersColors.current

    // La altura mínima de la fila se adapta al botón de texto más largo, para que ambos crezcan juntos
    // en lugar de cortar el texto cuando una etiqueta ocupa dos líneas (pantallas estrechas o fuente grande).
    Row(
        modifier = modifier
            .fillMaxWidth()
            .height(IntrinsicSize.Min),
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // La acción principal destaca con el color de acento; la secundaria usa la superficie de las tarjetas.
        Button(
            onClick = onAddProductClick,
            modifier = Modifier
                .weight(1f)
                .heightIn(min = 48.dp)
                .fillMaxHeight(),
            shape = RoundedCornerShape(12.dp),
            colors = ButtonDefaults.buttonColors(
                containerColor = colors.primary,
                contentColor = colors.textOnPrimary
            )
        ) {
            Text(
                text = stringResource(R.string.admin_panel_add_product),
                style = MaterialTheme.typography.labelLarge
            )
        }
        Button(
            onClick = onManageProductsClick,
            modifier = Modifier
                .weight(1f)
                .heightIn(min = 48.dp)
                .fillMaxHeight(),
            shape = RoundedCornerShape(12.dp),
            colors = ButtonDefaults.buttonColors(
                containerColor = colors.surface,
                contentColor = colors.textPrimary
            )
        ) {
            Text(
                text = stringResource(R.string.admin_panel_manage_products),
                style = MaterialTheme.typography.labelLarge
            )
        }
    }
}

/** Muestra los accesos del panel de administración. */
@Composable
@Preview(showBackground = true)
fun AdminPanelActionsPreview() {
    DevicersAppTheme {
        AdminPanelActions(
            onAddProductClick = {},
            onManageProductsClick = {},
            modifier = Modifier.padding(16.dp)
        )
    }
}
