package com.example.devicersapp.ui.screens.review.components

import androidx.annotation.StringRes
import androidx.compose.foundation.layout.Box
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.tooling.preview.Preview
import com.example.devicersapp.R
import com.example.devicersapp.ui.theme.DevicersAppTheme
import com.example.devicersapp.ui.theme.LocalDevicersColors

/**
 * Renderiza las acciones de una reseña; el ViewModel controla apertura y operaciones.
 *
 * @param showEdit Indica si se ofrece editar; el administrador solo puede eliminar reseñas ajenas.
 * @param deleteLabelResId Texto de la acción de eliminar, que distingue la eliminación hecha como administrador.
 */
@Composable
fun ReviewActionsMenu(
    expanded: Boolean,
    enabled: Boolean,
    onExpandedChange: (Boolean) -> Unit,
    onEdit: () -> Unit,
    onDelete: () -> Unit,
    modifier: Modifier = Modifier,
    showEdit: Boolean = true,
    @StringRes deleteLabelResId: Int = R.string.review_action_delete
) {
    val colors = LocalDevicersColors.current
    Box(modifier = modifier) {
        IconButton(
            onClick = { onExpandedChange(true) },
            enabled = enabled
        ) {
            Icon(
                painterResource(R.drawable.review_more_options),
                stringResource(R.string.review_actions_menu),
                tint = colors.textPrimary
            )
        }
        DropdownMenu(
            expanded = expanded,
            onDismissRequest = { onExpandedChange(false) },
            containerColor = colors.surface
        ) {
            DropdownMenuItem(
                text = {
                    Text(
                        stringResource(deleteLabelResId),
                        color = colors.textPrimary
                    )
                },
                enabled = enabled,
                onClick = onDelete
            )
            if (showEdit) {
                DropdownMenuItem(
                    text = {
                        Text(
                            stringResource(R.string.review_action_edit),
                            color = colors.textPrimary
                        )
                    },
                    enabled = enabled,
                    onClick = onEdit
                )
            }
        }
    }
}

/** Muestra el botón de opciones sin ejecutar acciones remotas. */
@Preview(showBackground = true)
@Composable
fun ReviewActionsMenuPreview() {
    DevicersAppTheme {
        ReviewActionsMenu(
            expanded = false,
            enabled = true,
            onExpandedChange = {},
            onEdit = {},
            onDelete = {})
    }
}

/** Muestra el menú abierto como lo ve un administrador: solo la eliminación, con su etiqueta propia. */
@Preview(showBackground = true)
@Composable
fun ReviewActionsMenuAdminPreview() {
    DevicersAppTheme {
        ReviewActionsMenu(
            expanded = true,
            enabled = true,
            onExpandedChange = {},
            onEdit = {},
            onDelete = {},
            showEdit = false,
            deleteLabelResId = R.string.review_action_delete_admin
        )
    }
}
