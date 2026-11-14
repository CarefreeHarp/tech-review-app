package com.example.devicersapp.ui.screens.access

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
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalWindowInfo
import androidx.compose.ui.platform.testTag
import com.example.devicersapp.ui.utils.adaptive.AppWindowSize
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.example.devicersapp.R
import com.example.devicersapp.ui.utils.form.errorShake
import com.example.devicersapp.ui.utils.form.FormError
import com.example.devicersapp.ui.screens.access.components.ForgotPasswordLink
import com.example.devicersapp.ui.theme.DevicersAppTheme
import com.example.devicersapp.ui.theme.LocalDevicersColors
import com.example.devicersapp.ui.utils.authentication.AuthenticationDividerText
import com.example.devicersapp.ui.utils.authentication.AuthenticationField
import com.example.devicersapp.ui.utils.authentication.AuthenticationFooter
import com.example.devicersapp.ui.utils.authentication.PrimaryButton
import com.example.devicersapp.ui.utils.authentication.ScreenTitle
import com.example.devicersapp.ui.utils.authentication.SocialButtons
import com.example.devicersapp.ui.utils.scaffold.DevicersScaffold
import com.example.devicersapp.ui.utils.navigation.TopBarStyle

/** Renderiza la pantalla de acceso y observa su estado desde el ViewModel. */
@Composable
fun AccessView(
    modifier: Modifier = Modifier,
    onSignInClick: () -> Unit,
    onCreateAccountClick: () -> Unit = {},
    viewModel: AccessViewModel,
    onSocialClick: (String) -> Unit = {},
    onForgotPasswordClick: (String) -> Unit = {}
) {
    val uiState by viewModel.uiState.collectAsState()
    val windowWidth = with(LocalDensity.current) {
        LocalWindowInfo.current.containerSize.width.toDp()
    }
    LaunchedEffect(windowWidth) {
        viewModel.onWindowWidthChanged(windowWidth)
    }

    AccessViewContent(
        state = uiState,
        onSocialClick = onSocialClick,
        // Se entrega el correo ya escrito para precargarlo en la pantalla de recuperación.
        onForgotPasswordClick = { onForgotPasswordClick(uiState.email.trim()) },
        onEmailChange = viewModel::onEmailChange,
        onPasswordChange = viewModel::onPasswordChange,
        onPasswordVisibilityChange = viewModel::onPasswordVisibilityChange,
        onSignInClick = {
            viewModel.onSignIn(onSignInSuccess = onSignInClick)
        },
        onCreateAccountClick = onCreateAccountClick,
        modifier = modifier
            .fillMaxSize()
            .background(LocalDevicersColors.current.background)
    )
}

/** Contenido visual y sin estado propio de la pantalla de acceso. */
@Composable
fun AccessViewContent(
    state: AccessState,
    onSocialClick: (String) -> Unit = {},
    onForgotPasswordClick: () -> Unit = {},
    onEmailChange: (String) -> Unit,
    onPasswordChange: (String) -> Unit,
    onPasswordVisibilityChange: () -> Unit,
    onSignInClick: () -> Unit,
    onCreateAccountClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Box(modifier = modifier.fillMaxSize()) {
        Column(
            modifier = Modifier
                .align(Alignment.TopCenter)
                .fillMaxHeight()
                .fillMaxWidth(state.contentWidthFraction)
                .verticalScroll(rememberScrollState())
                // Los porcentajes ya incluyen los márgenes laterales en ventanas intermedias y grandes.
                .padding(horizontal = if (state.windowSize == AppWindowSize.Compact) 24.dp else 0.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Spacer(modifier = Modifier.height(36.dp))

            ScreenTitle(
                R.string.sign_in_title,
                R.string.sign_in_description
            )

            Spacer(modifier = Modifier.height(32.dp))

            AuthenticationField(
                labelResId = R.string.email,
                placeholderResId = R.string.email_placeholder,
                value = state.email,
                onValueChange = onEmailChange,
                textFieldModifier = Modifier.testTag("access_email_field"),
                isError = state.signInErrorMessageResId != null && state.email.isBlank()
            )

            Spacer(modifier = Modifier.height(18.dp))

            AuthenticationField(
                labelResId = R.string.password,
                placeholderResId = R.string.password_placeholder,
                value = state.password,
                onValueChange = onPasswordChange,
                isPassword = true,
                isPasswordVisible = state.isPasswordVisible,
                onPasswordVisibilityChange = onPasswordVisibilityChange,
                textFieldModifier = Modifier.testTag("access_password_field"),
                isError = state.signInErrorMessageResId != null && state.password.isBlank()
            )

            ForgotPasswordLink(
                onClick = onForgotPasswordClick,
                modifier = Modifier
                    .align(Alignment.End)
                    .testTag("access_forgot_password")
            )

            val errorMessage = state.signInErrorMessageResId?.let { stringResource(it) }
                ?: state.signInErrorMessage
            if (errorMessage != null) {
                Spacer(modifier = Modifier.height(18.dp))
                FormError(
                    messages = if (state.signInErrorMessageResId == R.string.auth_error_required_fields) {
                        listOf(
                            stringResource(R.string.auth_error_email_required),
                            stringResource(R.string.auth_error_password_required)
                        )
                    } else {
                        listOf(errorMessage)
                    },
                    modifier = Modifier.testTag("access_error")
                )
            }

            Spacer(modifier = Modifier.height(18.dp))

            PrimaryButton(
                textResId = R.string.sign_in,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp)
                    .testTag("access_sign_in")
                    .errorShake(errorMessage != null),
                onClick = onSignInClick
            )

            Spacer(modifier = Modifier.height(26.dp))

            AuthenticationDividerText()

            Spacer(modifier = Modifier.height(18.dp))

            SocialButtons(
                onGoogleClick = { onSocialClick("google") },
                onFacebookClick = { onSocialClick("facebook") },
                onGithubClick = { onSocialClick("github") }
            )

            Spacer(modifier = Modifier.height(28.dp))

            AuthenticationFooter(
                textResId = R.string.no_account,
                actionResId = R.string.create_account,
                onActionClick = onCreateAccountClick,
                actionModifier = Modifier.testTag("access_create_account")
            )

            Spacer(modifier = Modifier.height(24.dp))
        }
    }
}

@Composable
@Preview(
    showBackground = true,
    heightDp = 800
)
fun AccessViewPreview() {
    DevicersAppTheme(darkTheme = false) {
        DevicersScaffold(topBarStyle = TopBarStyle.Authentication) { innerPadding ->
            AccessViewContent(
                modifier = Modifier.padding(innerPadding),
                state = AccessState(),
                onEmailChange = {},
                onPasswordChange = {},
                onPasswordVisibilityChange = {},
                onSignInClick = {},
                onCreateAccountClick = {}
            )
        }
    }
}

@Composable
@Preview(
    showBackground = true,
    heightDp = 800
)
fun AccessViewDarkPreview() {
    DevicersAppTheme(darkTheme = true) {
        DevicersScaffold(topBarStyle = TopBarStyle.Authentication) { innerPadding ->
            AccessViewContent(
                modifier = Modifier.padding(innerPadding),
                state = AccessState(),
                onEmailChange = {},
                onPasswordChange = {},
                onPasswordVisibilityChange = {},
                onSignInClick = {},
                onCreateAccountClick = {}
            )
        }
    }
}
