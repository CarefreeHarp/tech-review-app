package com.example.devicersapp.ui.screens.forgot_password

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalWindowInfo
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.example.devicersapp.R
import com.example.devicersapp.ui.utils.form.errorShake
import com.example.devicersapp.ui.screens.forgot_password.components.ForgotPasswordMessage
import com.example.devicersapp.ui.utils.form.FormError
import com.example.devicersapp.ui.theme.AuthenticationSupportText
import com.example.devicersapp.ui.theme.DevicersAppTheme
import com.example.devicersapp.ui.theme.LocalDevicersColors
import com.example.devicersapp.ui.utils.adaptive.AppWindowSize
import com.example.devicersapp.ui.utils.authentication.AuthenticationField
import com.example.devicersapp.ui.utils.authentication.AuthenticationFooter
import com.example.devicersapp.ui.utils.authentication.PrimaryButton
import com.example.devicersapp.ui.utils.authentication.ScreenTitle
import com.example.devicersapp.ui.utils.navigation.TopBarStyle
import com.example.devicersapp.ui.utils.scaffold.DevicersScaffold

/**
 * Pantalla para solicitar el correo de recuperación de contraseña.
 * Observa el estado del ViewModel y le delega la validación y el envío.
 *
 * @param viewModel ViewModel creado por la navegación con el correo precargado desde el acceso.
 * @param onSignInClick Regresa a la pantalla de acceso.
 * @param modifier Modificador aplicado al contenido de la pantalla.
 */
@Composable
fun ForgotPasswordView(
    viewModel: ForgotPasswordViewModel,
    onSignInClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val uiState by viewModel.uiState.collectAsState()
    val windowWidth = with(LocalDensity.current) {
        LocalWindowInfo.current.containerSize.width.toDp()
    }
    LaunchedEffect(windowWidth) {
        viewModel.onWindowWidthChanged(windowWidth)
    }

    ForgotPasswordViewContent(
        state = uiState,
        onEmailChange = viewModel::onEmailChange,
        onSendClick = viewModel::onSendResetEmail,
        onSignInClick = onSignInClick,
        modifier = modifier
            .fillMaxSize()
            .background(LocalDevicersColors.current.background)
    )
}

/** Contenido visual sin estado propio de la recuperación de contraseña. */
@Composable
fun ForgotPasswordViewContent(
    state: ForgotPasswordState,
    onEmailChange: (String) -> Unit,
    onSendClick: () -> Unit,
    onSignInClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    // El ancho útil y los márgenes coinciden con acceso en cada categoría de ventana.
    Box(
        modifier = modifier.fillMaxSize(),
        contentAlignment = Alignment.TopCenter
    ) {
        Column(
            modifier = Modifier
                .fillMaxHeight()
                .fillMaxWidth(state.contentWidthFraction)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = if (state.windowSize == AppWindowSize.Compact) 24.dp else 0.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Spacer(modifier = Modifier.height(36.dp))

            ScreenTitle(
                R.string.forgot_password_title,
                R.string.forgot_password_description
            )

            Spacer(modifier = Modifier.height(32.dp))

            AuthenticationField(
                labelResId = R.string.email,
                placeholderResId = R.string.email_placeholder,
                value = state.email,
                onValueChange = onEmailChange,
                textFieldModifier = Modifier.testTag("forgot_password_email_field"),
                isError = state.errorMessageResId != null
            )

            // Solo se muestra un mensaje a la vez: el error tiene prioridad sobre la confirmación.
            val errorMessage = state.errorMessageResId?.let { stringResource(it) } ?: state.errorMessage
            if (errorMessage != null) {
                Spacer(modifier = Modifier.height(18.dp))
                FormError(
                    messages = listOf(errorMessage),
                    modifier = Modifier.testTag("forgot_password_error")
                )
            } else if (state.isEmailSent) {
                Spacer(modifier = Modifier.height(18.dp))
                ForgotPasswordMessage(
                    message = stringResource(R.string.forgot_password_email_sent),
                    isError = false
                )
            }

            Spacer(modifier = Modifier.height(18.dp))

            PrimaryButton(
                textResId = if (state.isSending) R.string.forgot_password_sending else R.string.forgot_password_send,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp)
                    .testTag("forgot_password_send")
                    .errorShake(errorMessage != null),
                onClick = onSendClick
            )

            Spacer(modifier = Modifier.height(18.dp))

            // Las cuentas sociales no tienen contraseña propia, así que el enlace no les serviría.
            Text(
                text = stringResource(R.string.forgot_password_social_hint),
                modifier = Modifier.fillMaxWidth(),
                style = AuthenticationSupportText,
                color = LocalDevicersColors.current.textSecondary
            )

            Spacer(modifier = Modifier.height(28.dp))

            AuthenticationFooter(
                textResId = R.string.forgot_password_remembered,
                actionResId = R.string.sign_in,
                onActionClick = onSignInClick
            )

            Spacer(modifier = Modifier.height(24.dp))
        }
    }
}

/** Vista previa de la pantalla tras enviar el correo, en tema claro. */
@Composable
@Preview(
    showBackground = true,
    heightDp = 800
)
fun ForgotPasswordViewPreview() {
    DevicersAppTheme(darkTheme = false) {
        DevicersScaffold(topBarStyle = TopBarStyle.Authentication) { innerPadding ->
            ForgotPasswordViewContent(
                modifier = Modifier.padding(innerPadding),
                state = ForgotPasswordState(
                    email = stringResource(R.string.email_placeholder),
                    isEmailSent = true
                ),
                onEmailChange = {},
                onSendClick = {},
                onSignInClick = {}
            )
        }
    }
}

/** Vista previa de la pantalla vacía en tema oscuro. */
@Composable
@Preview(
    showBackground = true,
    heightDp = 800
)
fun ForgotPasswordViewDarkPreview() {
    DevicersAppTheme(darkTheme = true) {
        DevicersScaffold(topBarStyle = TopBarStyle.Authentication) { innerPadding ->
            ForgotPasswordViewContent(
                modifier = Modifier.padding(innerPadding),
                state = ForgotPasswordState(),
                onEmailChange = {},
                onSendClick = {},
                onSignInClick = {}
            )
        }
    }
}
