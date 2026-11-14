package com.example.devicersapp.ui.screens.socialauth

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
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
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalWindowInfo
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.example.devicersapp.R
import com.example.devicersapp.ui.utils.form.errorShake
import com.example.devicersapp.ui.utils.form.FormError
import com.example.devicersapp.ui.theme.DevicersAppTheme
import com.example.devicersapp.ui.theme.LocalDevicersColors
import com.example.devicersapp.ui.utils.adaptive.AppWindowSize
import com.example.devicersapp.ui.utils.authentication.AuthenticationField
import com.example.devicersapp.ui.utils.authentication.PrimaryButton
import com.example.devicersapp.ui.utils.authentication.ScreenTitle
import com.facebook.CallbackManager
import com.facebook.FacebookCallback
import com.facebook.FacebookException
import com.facebook.login.LoginManager
import com.facebook.login.LoginResult
import kotlinx.coroutines.CancellationException

/**
 * Conecta el proveedor recibido por navegación con su SDK y representa el estado del ViewModel.
 * El header compartido lo aporta el Scaffold de navegación con el estilo Authentication.
 *
 * @param provider Opción enviada desde Access o Register: google, facebook o github.
 * @param viewModel Coordina autenticación, consulta del perfil y validación del username.
 * @param onSuccess Navega a Home cuando el perfil está listo.
 * @param onCancel Regresa al destino que abrió este flujo.
 * @param modifier Ajusta el contenedor raíz de la pantalla.
 */
@Composable
fun SocialAuthView(
    provider: String,
    viewModel: SocialAuthViewModel,
    onSuccess: () -> Unit,
    onCancel: () -> Unit,
    modifier: Modifier = Modifier
) {
    val state by viewModel.uiState.collectAsState()
    val windowWidth = with(LocalDensity.current) {
        LocalWindowInfo.current.containerSize.width.toDp()
    }
    LaunchedEffect(windowWidth) {
        viewModel.onWindowWidthChanged(windowWidth)
    }
    val context = LocalContext.current
    val activity = context.findActivity()
    // Los callbacks del SDK deben usar la navegación más reciente sin volver a registrar el listener.
    val currentOnSuccess by rememberUpdatedState(onSuccess)
    val currentOnCancel by rememberUpdatedState(onCancel)
    // El SDK de Meta solo participa en Facebook, para que su configuración no afecte otros proveedores.
    val facebookConfigured = context.getString(R.string.facebook_client_token).isNotBlank()
    val launchFacebook: (() -> Unit)? = if (provider == "facebook" && facebookConfigured) {
        val callbackManager = remember { CallbackManager.Factory.create() }
        val loginManager = remember { runCatching { LoginManager.getInstance() }.getOrNull() }
        if (loginManager == null) {
            null
        } else {
            // El launcher abre Meta y entrega el resultado al CallbackManager, que invoca
            // onSuccess, onCancel u onError. La app recibe un token, nunca la contraseña de Facebook.
            val launcher = rememberLauncherForActivityResult(
                contract = loginManager.createLogInActivityResultContract(callbackManager)
            ) { }
            // Registrar mientras la vista existe y retirar al salir evita conservar callbacks de otra vista.
            DisposableEffect(callbackManager) {
                loginManager.registerCallback(
                    callbackManager,
                    object : FacebookCallback<LoginResult> {
                        override fun onSuccess(result: LoginResult) {
                            viewModel.finishFacebook(
                                token = result.accessToken.token,
                                errorMessage = context.getString(R.string.social_auth_error),
                                onSuccess = { currentOnSuccess() }
                            )
                        }

                        override fun onCancel() {
                            viewModel.cancel { currentOnCancel() }
                        }

                        override fun onError(error: FacebookException) {
                            viewModel.showError(context.getString(R.string.social_auth_error))
                        }
                    }
                )
                onDispose { loginManager.unregisterCallback(callbackManager) }
            }
            // Los permisos solicitados a Facebook se modifican aquí; no garantizan que haya correo disponible.
            val launch: () -> Unit = {
                launcher.launch(
                    listOf(
                        "email",
                        "public_profile"
                    )
                )
            }
            launch
        }
    } else {
        null
    }

    // La vista envía el argumento de navegación una vez por ViewModel; recomponer no debe abrir otro login.
    LaunchedEffect(provider) {
        if (!viewModel.beginAuthentication()) return@LaunchedEffect
        try {
            when (provider) {
                "google" -> viewModel.startGoogle(
                    activity = activity,
                    onSuccess = { currentOnSuccess() },
                    onCancel = { viewModel.cancel { currentOnCancel() } }
                )
                "facebook" -> {
                    if (launchFacebook != null) {
                        launchFacebook()
                    } else {
                        viewModel.showError(context.getString(R.string.social_facebook_unavailable))
                    }
                }
                "github" -> viewModel.startGithub(
                    activity = activity,
                    onSuccess = { currentOnSuccess() },
                    onCancel = { viewModel.cancel { currentOnCancel() } }
                )
                else -> viewModel.showError(context.getString(R.string.social_auth_error))
            }
        } catch (cancelled: CancellationException) {
            throw cancelled
        } catch (error: Exception) {
            viewModel.showError(context.getString(R.string.social_auth_error))
        }
    }

    // Durante el guardado se espera su confirmación; la cancelación del proveedor llega por su SDK.
    BackHandler {
        if (!state.isLoading) viewModel.cancel { currentOnCancel() }
    }
    SocialAuthViewContent(
        state = state,
        onUsernameChange = viewModel::onUsernameChange,
        onSubmit = {
            viewModel.createProfile(
                emptyNameMessage = context.getString(R.string.edit_profile_username_required),
                errorMessage = context.getString(R.string.social_profile_error),
                onSuccess = onSuccess
            )
        },
        onCancel = { viewModel.cancel(onCancel) },
        modifier = modifier
    )
}

/**
 * Presenta carga, errores o el formulario según el estado completo recibido.
 * Reutiliza los campos, botones y estilos de autenticación; solo emite eventos al padre.
 */
@Composable
fun SocialAuthViewContent(
    state: SocialAuthState,
    onUsernameChange: (String) -> Unit,
    onSubmit: () -> Unit,
    onCancel: () -> Unit,
    modifier: Modifier = Modifier
) {
    // Comparte con acceso los márgenes del formulario y conserva el fondo de toda la ventana.
    Box(
        modifier = modifier.fillMaxSize().background(LocalDevicersColors.current.background),
        contentAlignment = Alignment.TopCenter
    ) {
        Column(
            modifier = Modifier
                .fillMaxHeight()
                .fillMaxWidth(state.contentWidthFraction)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = if (state.windowSize == AppWindowSize.Compact) 24.dp else 0.dp)
        ) {
            Spacer(modifier = Modifier.height(36.dp))
            ScreenTitle(
                titleResId = if (state.needsUsername) R.string.social_profile_title else R.string.sign_in_title,
                descriptionResId = if (state.needsUsername) {
                    R.string.social_profile_description
                } else {
                    R.string.sign_in_description
                }
            )
            Spacer(modifier = Modifier.height(32.dp))
            if (state.isLoading) {
                CircularProgressIndicator(color = LocalDevicersColors.current.primary)
            } else {
                if (state.needsUsername) {
                    AuthenticationField(
                        labelResId = R.string.username,
                        placeholderResId = R.string.username_placeholder,
                        value = state.username,
                        onValueChange = onUsernameChange,
                        isError = state.errorMessage != null && state.username.isBlank()
                    )
                    Spacer(modifier = Modifier.height(24.dp))
                    state.errorMessage?.let { error ->
                        FormError(messages = listOf(error))
                        Spacer(modifier = Modifier.height(12.dp))
                    }
                    PrimaryButton(
                        textResId = R.string.social_profile_continue,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(52.dp)
                            .errorShake(state.errorMessage != null),
                        onClick = onSubmit
                    )
                }
                if (!state.needsUsername) {
                    state.errorMessage?.let { error ->
                        FormError(messages = listOf(error))
                    }
                }
                TextButton(onClick = onCancel) {
                    Text(
                        text = stringResource(R.string.social_auth_cancel),
                        color = LocalDevicersColors.current.primaryText
                    )
                }
            }
        }
    }
}

/** Resuelve la actividad incluso cuando Compose recibe un contexto decorado por el tema. */
private tailrec fun Context.findActivity(): Activity = when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.findActivity()
    else -> error("La autenticación social requiere una actividad Android.")
}

/** Muestra el formulario de nombre del perfil social. */
@Preview(showBackground = true)
@Composable
private fun SocialAuthViewPreview() {
    DevicersAppTheme {
        SocialAuthViewContent(
            state = SocialAuthState(
                isLoading = false,
                needsUsername = true
            ),
            onUsernameChange = {},
            onSubmit = {},
            onCancel = {}
        )
    }
}
