package com.example.devicersapp.ui.utils.authentication

import com.example.devicersapp.ui.theme.LocalDevicersColors

import androidx.annotation.DrawableRes
import androidx.annotation.StringRes
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.example.devicersapp.R
import com.example.devicersapp.ui.theme.AuthenticationFieldLabelText
import com.example.devicersapp.ui.theme.AuthenticationButtonText
import com.example.devicersapp.ui.theme.AuthenticationDescriptionText
import com.example.devicersapp.ui.theme.AuthenticationSupportText
import com.example.devicersapp.ui.theme.AuthenticationTitleText

/**
 * Renderiza el botón de acción principal compartido por las pantallas de autenticación.
 *
 * @param textResId Recurso de texto mostrado dentro del botón.
 * @param modifier Modificador aplicado al botón.
 * @param onClick Acción solicitada al pulsar el botón.
 */
@Composable
fun PrimaryButton(
    @StringRes textResId: Int,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    Button(
        onClick = onClick,
        modifier = modifier,
        shape = RoundedCornerShape(12.dp),
        colors = ButtonDefaults.buttonColors(
            containerColor = LocalDevicersColors.current.primary,
            contentColor = LocalDevicersColors.current.textOnPrimary
        ),
        contentPadding = PaddingValues(0.dp)
    ) {
        Text(
            text = stringResource(textResId),
            style = AuthenticationButtonText
        )
    }
}

/**
 * Muestra el encabezado compartido de acceso y registro con la marca y el tema activo.
 *
 * @param modifier Modificador aplicado a la fila del encabezado.
 * @param logoAccessory Adorno opcional dibujado sobre el logo, como el gorro de una festividad.
 */
@Composable
fun AuthenticationHeader(
    modifier: Modifier = Modifier,
    logoAccessory: (@Composable BoxScope.() -> Unit)? = null
) {
    val logoRes = if (LocalDevicersColors.current.isDarkTheme) {
        R.drawable.logo_oscuro
    } else {
        R.drawable.logo_claro
    }

    Row(
        modifier = modifier.fillMaxWidth(),
        // El Figma editorial centra la marca en el encabezado de todas las pantallas.
        horizontalArrangement = Arrangement.Center,
        verticalAlignment = Alignment.CenterVertically
    ) {
        // La caja tiene el tamaño exacto del logo, para que un adorno se alinee con sus esquinas.
        Box {
            Image(
                painter = painterResource(logoRes),
                contentDescription = stringResource(R.string.devicers_logo_description),
                modifier = Modifier.size(
                    width = 186.dp,
                    height = 50.dp
                )
            )
            logoAccessory?.invoke(this)
        }
    }
}

/**
 * Muestra el título y la descripción de apoyo de una pantalla de autenticación.
 *
 * @param titleResId Recurso de texto del título.
 * @param descriptionResId Recurso de texto de la descripción.
 * @param modifier Modificador aplicado al contenedor.
 */
@Composable
fun ScreenTitle(
    @StringRes titleResId: Int,
    @StringRes descriptionResId: Int,
    modifier: Modifier = Modifier
) {
    Column(modifier = modifier.fillMaxWidth()) {
        Text(
            text = stringResource(titleResId),
            color = LocalDevicersColors.current.textPrimary,
            style = AuthenticationTitleText
        )
        Spacer(modifier = Modifier.height(10.dp))
        Text(
            text = stringResource(descriptionResId),
            color = LocalDevicersColors.current.textSecondary,
            style = AuthenticationDescriptionText
        )
    }
}

/**
 * Renderiza un campo visual de autenticación, con soporte opcional para contraseña.
 *
 * @param labelResId Recurso de texto de la etiqueta.
 * @param placeholderResId Recurso opcional del texto de ejemplo.
 * @param value Texto actual controlado por la pantalla que usa el campo.
 * @param onValueChange Acción que solicita actualizar el texto del campo.
 * @param isPassword Indica si se debe mostrar la acción visual de contraseña.
 * @param isPasswordVisible Indica si el contenido de la contraseña está visible.
 * @param onPasswordVisibilityChange Acción que solicita alternar la visibilidad de la contraseña.
 * @param modifier Modificador aplicado al contenedor del campo.
 * @param textFieldModifier Modificador aplicado directamente al campo editable.
 * @param keyboardOptions Teclado sugerido, por ejemplo el numérico para fechas.
 * @param visualTransformation Formato visual del texto cuando el campo no es de contraseña.
 */
@Composable
fun AuthenticationField(
    @StringRes labelResId: Int,
    @StringRes placeholderResId: Int? = null,
    value: String,
    onValueChange: (String) -> Unit,
    isPassword: Boolean = false,
    isPasswordVisible: Boolean = false,
    onPasswordVisibilityChange: () -> Unit = {},
    modifier: Modifier = Modifier,
    textFieldModifier: Modifier = Modifier,
    isError: Boolean = false,
    keyboardOptions: KeyboardOptions = KeyboardOptions.Default,
    visualTransformation: VisualTransformation = VisualTransformation.None
) {
    // Mantiene el punto personalizado para ocultar cada carácter de la contraseña.
    val passwordMask = stringResource(R.string.password_mask_character).first()

    Column(modifier = modifier.fillMaxWidth()) {
        Text(
            text = stringResource(labelResId),
            color = LocalDevicersColors.current.textPrimary,
            style = AuthenticationFieldLabelText
        )
        Spacer(modifier = Modifier.height(5.dp))
        OutlinedTextField(
            value = value,
            onValueChange = onValueChange,
            modifier = textFieldModifier.fillMaxWidth().height(56.dp),
            shape = RoundedCornerShape(12.dp),
            placeholder = {
                Text(
                    text = placeholderResId?.let { stringResource(it) }.orEmpty(),
                    color = LocalDevicersColors.current.textSecondary,
                    style = MaterialTheme.typography.bodySmall
                )
            },
            trailingIcon = if (isPassword) {
                {
                    // La pantalla propietaria cambia el estado para sincronizar campos de contraseña relacionados.
                    IconButton(onClick = onPasswordVisibilityChange) {
                        Icon(
                            painter = painterResource(
                                if (isPasswordVisible) R.drawable.eye else R.drawable.hidden
                            ),
                            contentDescription = stringResource(
                                if (isPasswordVisible) R.string.hide_password else R.string.show_password
                            ),
                            modifier = Modifier.size(20.dp),
                            tint = LocalDevicersColors.current.textSecondary
                        )
                    }
                }
            } else {
                null
            },
            isError = isError,
            singleLine = true,
            keyboardOptions = keyboardOptions,
            // La máscara de contraseña tiene prioridad; el resto de campos usa el formato que reciba la pantalla.
            visualTransformation = if (isPassword && !isPasswordVisible) {
                PasswordVisualTransformation(mask = passwordMask)
            } else {
                visualTransformation
            },
            colors = OutlinedTextFieldDefaults.colors(
                focusedTextColor = LocalDevicersColors.current.textPrimary,
                unfocusedTextColor = LocalDevicersColors.current.textPrimary,
                // Los campos se apoyan en la superficie principal, igual que las tarjetas del Figma.
                focusedContainerColor = LocalDevicersColors.current.surface,
                unfocusedContainerColor = LocalDevicersColors.current.surface,
                focusedBorderColor = LocalDevicersColors.current.primary,
                unfocusedBorderColor = LocalDevicersColors.current.border,
                cursorColor = LocalDevicersColors.current.primary,
                errorBorderColor = LocalDevicersColors.current.error
            )
        )
    }
}

/**
 * Muestra el texto que separa el formulario de las alternativas de acceso social.
 *
 * @param modifier Modificador aplicado al texto.
 */
@Composable
fun AuthenticationDividerText(modifier: Modifier = Modifier) {
    Text(
        text = stringResource(R.string.continue_with),
        modifier = modifier,
        // El acento acompaña a las alternativas sociales que introduce este texto.
        color = LocalDevicersColors.current.primaryText,
        style = AuthenticationSupportText
    )
}

/**
 * Renderiza un botón social con su ícono, su etiqueta y su descripción accesible.
 *
 * @param iconResId Recurso del ícono social.
 * @param labelResId Recurso de la etiqueta corta mostrada junto al ícono.
 * @param contentDescriptionResId Recurso de texto usado como descripción accesible.
 * @param modifier Modificador aplicado al botón.
 * @param onClick Evento que la pantalla conecta con el flujo del proveedor.
 */
@Composable
fun SocialButton(
    @DrawableRes iconResId: Int,
    @StringRes labelResId: Int,
    @StringRes contentDescriptionResId: Int,
    modifier: Modifier = Modifier,
    onClick: () -> Unit = {}
) {
    val colors = LocalDevicersColors.current
    Button(
        onClick = onClick,
        modifier = modifier.height(44.dp),
        shape = RoundedCornerShape(12.dp),
        colors = ButtonDefaults.buttonColors(
            containerColor = colors.surface,
            contentColor = colors.primaryText
        ),
        border = BorderStroke(
            1.dp,
            colors.border
        ),
        contentPadding = PaddingValues(horizontal = 8.dp)
    ) {
        Icon(
            painter = painterResource(iconResId),
            contentDescription = stringResource(contentDescriptionResId),
            // El acento distingue las alternativas sociales del formulario principal.
            tint = colors.primaryText,
            modifier = Modifier.size(16.dp)
        )
        Spacer(modifier = Modifier.width(6.dp))
        Text(
            text = stringResource(labelResId),
            color = colors.primaryText,
            style = AuthenticationSupportText,
            fontWeight = FontWeight.Medium,
            // Las etiquetas conviven en una sola fila, así que no deben partirse.
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

/**
 * Muestra las alternativas sociales de Google, Facebook y GitHub.
 *
 * La pantalla decide la navegación; estos controles solo notifican la opción elegida.
 *
 * @param modifier Modificador aplicado a la fila de acciones.
 * @param onGoogleClick Solicita autenticar con Google.
 * @param onFacebookClick Solicita autenticar con Facebook.
 * @param onGithubClick Solicita autenticar con GitHub.
 */
@Composable
fun SocialButtons(
    modifier: Modifier = Modifier,
    onGoogleClick: () -> Unit = {},
    onFacebookClick: () -> Unit = {},
    onGithubClick: () -> Unit = {}
) {
    Row(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        SocialButton(
            iconResId = R.drawable.google,
            labelResId = R.string.social_google,
            contentDescriptionResId = R.string.google_sign_in,
            modifier = Modifier.weight(1f),
            onClick = onGoogleClick
        )
        SocialButton(
            iconResId = R.drawable.facebook_app_symbol,
            labelResId = R.string.social_facebook,
            contentDescriptionResId = R.string.facebook_sign_in,
            modifier = Modifier.weight(1f),
            onClick = onFacebookClick
        )
        SocialButton(
            iconResId = R.drawable.github_icon,
            labelResId = R.string.social_github,
            contentDescriptionResId = R.string.github_sign_in,
            modifier = Modifier.weight(1f),
            onClick = onGithubClick
        )
    }
}

/**
 * Muestra el mensaje sobre el estado de la cuenta y su acción visual asociada.
 *
 * @param textResId Recurso del mensaje principal.
 * @param actionResId Recurso de la acción mostrada como enlace.
 * @param modifier Modificador aplicado a la fila.
 */
@Composable
fun AuthenticationFooter(
    @StringRes textResId: Int,
    @StringRes actionResId: Int,
    onActionClick: () -> Unit = {},
    modifier: Modifier = Modifier,
    actionModifier: Modifier = Modifier
) {
    val colors = LocalDevicersColors.current

    Row(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.Center,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = stringResource(textResId),
            color = colors.primaryText,
            style = AuthenticationSupportText
        )

        Spacer(modifier = Modifier.width(5.dp))

        Text(
            text = stringResource(actionResId),
            modifier = actionModifier.clickable(onClick = onActionClick),
            color = colors.primaryText,
            style = AuthenticationSupportText,
            fontWeight = FontWeight.Bold
        )
    }
}

/** Muestra una vista previa del botón principal de autenticación. */
@Composable
@Preview(showBackground = true)
fun PrimaryButtonPreview() {
    PrimaryButton(
        R.string.sign_in,
        Modifier.fillMaxWidth().height(48.dp),
        {})
}

/** Muestra una vista previa del encabezado de autenticación. */
@Composable
@Preview(showBackground = true)
fun AuthenticationHeaderPreview() {
    AuthenticationHeader()
}

/** Muestra una vista previa del título de inicio de sesión. */
@Composable
@Preview(showBackground = true)
fun ScreenTitlePreview() {
    ScreenTitle(
        R.string.sign_in_title,
        R.string.sign_in_description
    )
}

/** Muestra una vista previa de un campo de contraseña. */
@Composable
@Preview(showBackground = true)
fun AuthenticationFieldPreview() {
    AuthenticationField(
        labelResId = R.string.password,
        placeholderResId = R.string.password_placeholder,
        value = "",
        onValueChange = {},
        isPassword = true
    )
}

/** Muestra una vista previa del texto divisor. */
@Composable
@Preview(showBackground = true)
fun AuthenticationDividerTextPreview() {
    AuthenticationDividerText()
}

/** Muestra una vista previa de un botón social. */
@Composable
@Preview(showBackground = true)
fun SocialButtonPreview() {
    SocialButton(
        iconResId = R.drawable.google,
        labelResId = R.string.social_google,
        contentDescriptionResId = R.string.google_sign_in
    )
}

/** Muestra una vista previa de las acciones sociales. */
@Composable
@Preview(showBackground = true)
fun SocialButtonsPreview() {
    SocialButtons()
}

/** Muestra una vista previa del pie de autenticación. */
@Composable
@Preview(showBackground = true)
fun AuthenticationFooterPreview() {
    AuthenticationFooter(
        R.string.no_account,
        R.string.create_account
    )
}
