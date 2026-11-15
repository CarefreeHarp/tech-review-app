package com.example.devicersapp.ui.screens.register

import androidx.compose.material3.Text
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
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalWindowInfo
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.example.devicersapp.R
import com.example.devicersapp.ui.utils.form.errorShake
import com.example.devicersapp.ui.utils.form.FormError
import com.example.devicersapp.ui.theme.DevicersAppTheme
import com.example.devicersapp.ui.theme.LocalDevicersColors
import com.example.devicersapp.ui.utils.adaptive.AppWindowSize
import com.example.devicersapp.ui.utils.authentication.AuthenticationDividerText
import com.example.devicersapp.ui.utils.authentication.AuthenticationField
import com.example.devicersapp.ui.utils.authentication.AuthenticationFooter
import com.example.devicersapp.ui.utils.authentication.PrimaryButton
import com.example.devicersapp.ui.utils.authentication.ScreenTitle
import com.example.devicersapp.ui.utils.authentication.SocialButtons
import com.example.devicersapp.ui.utils.search.ReleaseDatePicker
import com.example.devicersapp.ui.theme.AuthenticationFieldLabelText
import com.example.devicersapp.ui.utils.scaffold.DevicersScaffold
import com.example.devicersapp.ui.utils.navigation.TopBarStyle

/** Renderiza el registro y conecta sus eventos con el estado del ViewModel. */
@Composable
fun RegisterView(
    onCreateAccountClick: () -> Unit = {},
    onSignInClick: () -> Unit = {},
    modifier: Modifier = Modifier,
    viewModel: RegisterViewModel,
    onSocialClick: (String) -> Unit = {}
) {
    val uiState by viewModel.uiState.collectAsState()
    val windowWidth = with(LocalDensity.current) {
        LocalWindowInfo.current.containerSize.width.toDp()
    }
    LaunchedEffect(windowWidth) {
        viewModel.onWindowWidthChanged(windowWidth)
    }

    RegisterViewContent(
        state = uiState,
        onSocialClick = onSocialClick,
        onUsernameChange = viewModel::onUsernameChange,
        onEmailChange = viewModel::onEmailChange,
        onBirthDateChange = viewModel::onBirthDateChange,
        onBirthDatePickerOpen = { viewModel.setBirthDatePickerVisible(true) },
        onBirthDatePickerDismiss = { viewModel.setBirthDatePickerVisible(false) },
        onPasswordChange = viewModel::onPasswordChange,
        onConfirmationPasswordChange = viewModel::onConfirmationPasswordChange,
        onPasswordVisibilityChange = viewModel::onPasswordVisibilityChange,
        onCreateAccount = {
            viewModel.onCreateAccount(onRegistrationSuccess = onCreateAccountClick)
        },
        onSignInClick = onSignInClick,
        modifier = modifier
            .fillMaxSize()
            .background(LocalDevicersColors.current.background)
    )
}

/** Ensambla el formulario controlado por el estado inmutable de registro. */
@Composable
fun RegisterViewContent(
    state: RegisterState,
    onSocialClick: (String) -> Unit = {},
    onUsernameChange: (String) -> Unit,
    onEmailChange: (String) -> Unit,
    onBirthDateChange: (String) -> Unit,
    onBirthDatePickerOpen: () -> Unit = {},
    onBirthDatePickerDismiss: () -> Unit = {},
    onPasswordChange: (String) -> Unit,
    onConfirmationPasswordChange: (String) -> Unit,
    onPasswordVisibilityChange: () -> Unit,
    onCreateAccount: () -> Unit,
    onSignInClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    // Comparte los márgenes porcentuales de acceso sin añadir padding a esos porcentajes.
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
                R.string.create_account_title,
                R.string.create_account_description
            )
            Spacer(modifier = Modifier.height(32.dp))
            AuthenticationField(
                labelResId = R.string.username,
                placeholderResId = R.string.username_placeholder,
                value = state.username,
                onValueChange = onUsernameChange,
                textFieldModifier = Modifier.testTag("register_username"),
                isError = state.showValidationWarning && !state.isUsernameValid
            )
            Spacer(modifier = Modifier.height(18.dp))
            AuthenticationField(
                labelResId = R.string.email,
                placeholderResId = R.string.email_placeholder,
                value = state.email,
                onValueChange = onEmailChange,
                textFieldModifier = Modifier.testTag("register_email"),
                isError = state.showValidationWarning && !state.isEmailValid
            )
            Spacer(modifier = Modifier.height(18.dp))
            Text(
                text = stringResource(R.string.birth_date),
                modifier = Modifier.fillMaxWidth(),
                style = AuthenticationFieldLabelText,
                color = LocalDevicersColors.current.textPrimary
            )
            Spacer(modifier = Modifier.height(5.dp))
            ReleaseDatePicker(
                launchDate = state.birthDateDisplay,
                showPicker = state.showBirthDatePicker,
                onOpen = onBirthDatePickerOpen,
                onDismiss = onBirthDatePickerDismiss,
                onDateChange = onBirthDateChange,
                isError = state.showValidationWarning && state.birthDateError != null,
                modifier = Modifier
                    .height(56.dp)
                    .testTag("register_birth_date")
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
                textFieldModifier = Modifier.testTag("register_password"),
                isError = state.showValidationWarning && !state.isPasswordValid
            )
            Spacer(modifier = Modifier.height(18.dp))
            AuthenticationField(
                labelResId = R.string.confirm_password,
                placeholderResId = R.string.password_placeholder,
                value = state.confirmationPassword,
                onValueChange = onConfirmationPasswordChange,
                isPassword = true,
                isPasswordVisible = state.isPasswordVisible,
                onPasswordVisibilityChange = onPasswordVisibilityChange,
                textFieldModifier = Modifier.testTag("register_confirmation"),
                isError = state.showValidationWarning && !state.isConfirmationPasswordValid
            )
            Spacer(modifier = Modifier.height(24.dp))

            if (state.showValidationWarning &&
                (!state.isUsernameValid || !state.isEmailValid || !state.isPasswordValid ||
                    !state.isConfirmationPasswordValid ||
                    state.birthDateError != null ||
                    state.registrationErrorMessage != null)
            ) {
                val errors = buildList {
                    if (!state.isUsernameValid) add(stringResource(R.string.edit_profile_username_required))
                    if (!state.isEmailValid) add(stringResource(R.string.register_validation_email))
                    if (!state.isPasswordValid) add(stringResource(R.string.register_validation_password))
                    if (!state.isConfirmationPasswordValid) add(stringResource(R.string.register_validation_confirmation))
                    state.birthDateError?.let { add(stringResource(it.messageResId, *it.formatArgs.toTypedArray())) }
                    state.registrationErrorMessage?.let { add(it) }
                }
                FormError(messages = errors)
                Spacer(modifier = Modifier.height(12.dp))
            }

            PrimaryButton(
                textResId = R.string.create_account,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp)
                    .testTag("register_submit")
                    .errorShake(state.showValidationWarning && (!state.isUsernameValid || !state.isEmailValid || !state.isPasswordValid || !state.isConfirmationPasswordValid || state.registrationErrorMessage != null)),
                onClick = onCreateAccount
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
                textResId = R.string.already_have_account,
                actionResId = R.string.sign_in,
                onActionClick = onSignInClick
            )
            Spacer(modifier = Modifier.height(24.dp))
        }
    }
}

/** Muestra la vista de registro completa en tema claro. */
@Composable
@Preview(
    showBackground = true,
    heightDp = 900
)
fun RegisterViewPreview() {
    DevicersAppTheme(darkTheme = false) {
        DevicersScaffold(topBarStyle = TopBarStyle.Authentication) { innerPadding ->
            RegisterViewContent(
                modifier = Modifier.padding(innerPadding),
                state = RegisterState(),
                onUsernameChange = {},
                onEmailChange = {},
                onBirthDateChange = {},
                onPasswordChange = {},
                onConfirmationPasswordChange = {},
                onPasswordVisibilityChange = {},
                onCreateAccount = {},
                onSignInClick = {}
            )
        }
    }
}

/** Muestra la vista de registro completa en tema oscuro. */
@Composable
@Preview(
    showBackground = true,
    heightDp = 900
)
fun RegisterViewDarkPreview() {
    DevicersAppTheme(darkTheme = true) {
        DevicersScaffold(topBarStyle = TopBarStyle.Authentication) { innerPadding ->
            RegisterViewContent(
                modifier = Modifier.padding(innerPadding),
                state = RegisterState(),
                onUsernameChange = {},
                onEmailChange = {},
                onBirthDateChange = {},
                onPasswordChange = {},
                onConfirmationPasswordChange = {},
                onPasswordVisibilityChange = {},
                onCreateAccount = {},
                onSignInClick = {}
            )
        }
    }
}
