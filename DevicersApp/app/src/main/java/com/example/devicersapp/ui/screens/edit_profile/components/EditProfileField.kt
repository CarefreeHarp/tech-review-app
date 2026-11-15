package com.example.devicersapp.ui.screens.edit_profile.components

import androidx.annotation.StringRes
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.example.devicersapp.R
import com.example.devicersapp.ui.theme.AuthenticationFieldLabelText
import com.example.devicersapp.ui.theme.DevicersAppTheme
import com.example.devicersapp.ui.theme.LocalDevicersColors
import com.example.devicersapp.ui.utils.birthday.BirthDateVisualTransformation

/**
 * Renderiza un campo del perfil controlado por el padre, con opción de lectura y varias líneas.
 *
 * @param labelResId Recurso de la etiqueta mostrada sobre el campo.
 * @param value Texto actual controlado por la pantalla.
 * @param onValueChange Acción que solicita actualizar el texto.
 * @param modifier Modificador aplicado al contenedor del campo.
 * @param readOnly Indica si el campo solo muestra el valor.
 * @param multiline Indica si el campo admite varias líneas.
 * @param placeholderResId Recurso opcional del texto de ejemplo.
 * @param keyboardOptions Teclado sugerido, por ejemplo el numérico para fechas.
 * @param visualTransformation Formato visual del texto sin alterar el valor guardado.
 */
@Composable
fun EditProfileField(
    @StringRes labelResId: Int,
    value: String,
    onValueChange: (String) -> Unit,
    modifier: Modifier = Modifier,
    readOnly: Boolean = false,
    multiline: Boolean = false,
    isError: Boolean = false,
    @StringRes placeholderResId: Int? = null,
    keyboardOptions: KeyboardOptions = KeyboardOptions.Default,
    visualTransformation: VisualTransformation = VisualTransformation.None
) {
    val colors = LocalDevicersColors.current
    Column(modifier = modifier.fillMaxWidth()) {
        Text(
            stringResource(labelResId),
            style = AuthenticationFieldLabelText,
            color = colors.textPrimary
        )
        Spacer(Modifier.height(6.dp))
        OutlinedTextField(
            value = value,
            onValueChange = onValueChange,
            readOnly = readOnly,
            isError = isError,
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(12.dp),
            textStyle = MaterialTheme.typography.bodyMedium,
            placeholder = placeholderResId?.let {
                {
                    Text(
                        stringResource(it),
                        color = colors.textSecondary,
                        style = MaterialTheme.typography.bodyMedium
                    )
                }
            },
            singleLine = !multiline,
            minLines = if (multiline) 4 else 1,
            keyboardOptions = keyboardOptions,
            visualTransformation = visualTransformation,
            colors = OutlinedTextFieldDefaults.colors(
                focusedTextColor = colors.textPrimary,
                unfocusedTextColor = colors.textPrimary,
                focusedContainerColor = colors.surface,
                unfocusedContainerColor = colors.surface,
                focusedBorderColor = colors.primary,
                unfocusedBorderColor = colors.border,
                cursorColor = colors.primary,
                errorBorderColor = colors.error
            )
        )
    }
}

/** Previsualiza un campo con el estilo compartido de formularios. */
@Preview(showBackground = true)
@Composable
fun EditProfileFieldPreview() {
    DevicersAppTheme {
        EditProfileField(
            R.string.username,
            stringResource(R.string.username_placeholder),
            {})
    }
}

/** Previsualiza el campo de fecha de nacimiento con el formato DD / MM / AAAA. */
@Preview(showBackground = true)
@Composable
fun EditProfileBirthDateFieldPreview() {
    DevicersAppTheme {
        EditProfileField(
            labelResId = R.string.birth_date,
            value = "15032000",
            onValueChange = {},
            placeholderResId = R.string.birth_date_placeholder,
            visualTransformation = BirthDateVisualTransformation
        )
    }
}
