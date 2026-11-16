package com.example.devicersapp.ui.screens.edit_profile

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalWindowInfo
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.example.devicersapp.R
import com.example.devicersapp.ui.utils.form.errorShake
import com.example.devicersapp.ui.utils.form.FormError
import com.example.devicersapp.ui.screens.edit_profile.components.DeleteAccountDialog
import com.example.devicersapp.ui.screens.edit_profile.components.EditProfileSkeleton
import com.example.devicersapp.ui.screens.edit_profile.components.EditProfileField
import com.example.devicersapp.ui.screens.edit_profile.components.EditProfilePhoto
import com.example.devicersapp.ui.theme.DevicersAppTheme
import com.example.devicersapp.ui.theme.LocalDevicersColors
import com.example.devicersapp.ui.utils.adaptive.AppWindowSize
import com.example.devicersapp.ui.utils.search.ReleaseDatePicker
import com.example.devicersapp.ui.theme.AuthenticationFieldLabelText
import com.example.devicersapp.ui.utils.profile.ProfileLoadStatus
import com.example.devicersapp.ui.utils.scaffold.DevicersScaffold
import com.example.devicersapp.ui.utils.navigation.TopBarStyle

/** Observa el formulario y conecta el selector de fotos con su ViewModel explícito. */
@Composable
fun EditProfileView(
    viewModel: EditProfileViewModel,
    onSaved: () -> Unit,
    onCancel: () -> Unit,
    onAccountDeleted: () -> Unit,
    modifier: Modifier = Modifier
) {
    val state by viewModel.uiState.collectAsState()
    val windowWidth = with(LocalDensity.current) {
        LocalWindowInfo.current.containerSize.width.toDp()
    }
    LaunchedEffect(windowWidth) {
        viewModel.onWindowWidthChanged(windowWidth)
    }
    val picker = rememberLauncherForActivityResult(ActivityResultContracts.GetContent()) { photo ->
        photo?.let(viewModel::onPhotoSelected)
    }
    EditProfileViewContent(
        state = state,
        onUsernameChange = viewModel::onUsernameChange,
        onBiographyChange = viewModel::onBiographyChange,
        onBirthDateChange = viewModel::onBirthDateChange,
        onBirthDatePickerOpen = { viewModel.setBirthDatePickerVisible(true) },
        onBirthDatePickerDismiss = { viewModel.setBirthDatePickerVisible(false) },
        onChoosePhoto = { picker.launch("image/*") },
        onSave = { viewModel.save(onSaved) },
        onCancel = onCancel,
        onRetry = viewModel::loadProfile,
        onDeleteClick = { viewModel.setDeleteDialogVisible(true) },
        onDeleteDismiss = { viewModel.setDeleteDialogVisible(false) },
        onDeleteConfirm = { viewModel.deleteAccount(onAccountDeleted) },
        modifier = modifier.fillMaxSize().background(LocalDevicersColors.current.background)
    )
}

/** Ensambla la foto y los campos del perfil sin decidir la identidad ni persistir datos. */
@Composable
fun EditProfileViewContent(
    state: EditProfileState,
    onUsernameChange: (String) -> Unit,
    onBiographyChange: (String) -> Unit,
    onBirthDateChange: (String) -> Unit,
    onBirthDatePickerOpen: () -> Unit = {},
    onBirthDatePickerDismiss: () -> Unit = {},
    onChoosePhoto: () -> Unit,
    onSave: () -> Unit,
    onCancel: () -> Unit,
    onRetry: () -> Unit,
    onDeleteClick: () -> Unit = {},
    onDeleteDismiss: () -> Unit = {},
    onDeleteConfirm: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    val colors = LocalDevicersColors.current
    if (state.showDeleteDialog) {
        DeleteAccountDialog(
            onConfirm = onDeleteConfirm,
            onDismiss = onDeleteDismiss,
            inProgress = state.deletingAccount
        )
    }
    // Centra todo el formulario; el encabezado de navegación queda fuera de estos márgenes.
    Box(
        modifier = modifier.fillMaxSize(),
        contentAlignment = Alignment.TopCenter
    ) {
        val contentModifier = Modifier
            .fillMaxHeight()
            .fillMaxWidth(state.contentWidthFraction)
        if (state.loading) {
            EditProfileSkeleton(
                modifier = contentModifier,
                state = state
            )
            return@Box
        }
        if (!state.loaded) {
            ProfileLoadStatus(
                state.errorMessageResId,
                onRetry,
                contentModifier
            )
            return@Box
        }
        LazyColumn(
            modifier = contentModifier.padding(
                horizontal = if (state.windowSize == AppWindowSize.Compact) 20.dp else 0.dp
            ),
            verticalArrangement = Arrangement.spacedBy(20.dp)
        ) {
            item {
                Column(
                    Modifier.fillMaxWidth().padding(top = 24.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    EditProfilePhoto(
                        state.selectedPhoto?.toString() ?: state.profileImageUrl,
                        onChoosePhoto
                    )
                }
            }
            item {
                EditProfileField(
                    R.string.username,
                    state.username,
                    onUsernameChange,
                    isError = state.errorMessageResId == R.string.edit_profile_username_required
                )
            }
            item {
                EditProfileField(
                    R.string.edit_profile_biography,
                    state.biography,
                    onBiographyChange,
                    multiline = true
                )
            }
            item {
                Column(modifier = Modifier.fillMaxWidth()) {
                    Text(
                        text = stringResource(R.string.birth_date),
                        style = AuthenticationFieldLabelText,
                        color = colors.textPrimary
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    ReleaseDatePicker(
                        launchDate = state.birthDateDisplay,
                        showPicker = state.showBirthDatePicker,
                        onOpen = onBirthDatePickerOpen,
                        onDismiss = onBirthDatePickerDismiss,
                        onDateChange = onBirthDateChange,
                        isError = state.birthDateError != null,
                        modifier = Modifier.height(56.dp)
                    )
                }
            }
            item {
                EditProfileField(
                    R.string.email,
                    state.email,
                    {},
                    readOnly = true
                )
            }
            item {
                state.errorMessageResId?.let {
                    FormError(messages = listOf(stringResource(it)))
                }
                // El motivo concreto del rechazo se completa con datos como los días del mes o la edad mínima.
                state.birthDateError?.let { error ->
                    Text(
                        stringResource(
                            error.messageResId,
                            *error.formatArgs.toTypedArray()
                        ),
                        color = colors.error,
                        style = MaterialTheme.typography.bodyMedium
                    )
                }
                Button(
                    onClick = onSave,
                    modifier = Modifier.fillMaxWidth().errorShake(state.errorMessageResId != null),
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = colors.primary,
                        contentColor = colors.textOnPrimary
                    )
                ) {
                    Text(
                        stringResource(R.string.edit_review_save),
                        style = MaterialTheme.typography.labelLarge
                    )
                }
                TextButton(
                    onClick = onCancel,
                    modifier = Modifier.fillMaxWidth().padding(bottom = 24.dp)
                ) {
                    Text(
                        stringResource(R.string.edit_profile_cancel),
                        color = colors.primaryText
                    )
                }
            }
            item {
                state.deletionErrorResId?.let { error ->
                    FormError(messages = listOf(stringResource(error)))
                }
                TextButton(
                    onClick = onDeleteClick,
                    enabled = !state.deletingAccount,
                    modifier = Modifier.fillMaxWidth().padding(bottom = 24.dp)
                ) {
                    Text(
                        text = stringResource(R.string.delete_account_title),
                        color = colors.error,
                        style = MaterialTheme.typography.labelLarge
                    )
                }
            }
        }
    }
}

/** Previsualiza el formulario sin crear cuentas ni conectarse a servicios remotos. */
@Preview(
    showBackground = true,
    heightDp = 900
)
@Composable
fun EditProfileViewPreview() {
    val username = stringResource(R.string.username_placeholder)
    val biography = stringResource(R.string.profile_biography)
    val email = stringResource(R.string.email_placeholder)
    DevicersAppTheme {
        DevicersScaffold(topBarStyle = TopBarStyle.EditProfile) { padding ->
            EditProfileViewContent(
                state = EditProfileState(
                username = username,
                biography = biography,
                birthDate = "15032000",
                email = email,
                loading = false,
                loaded = true
            ),
                onUsernameChange = {},
                onBiographyChange = {},
                onBirthDateChange = {},
                onChoosePhoto = {},
                onSave = {},
                onCancel = {},
                onRetry = {},
                modifier = Modifier.padding(padding)
            )
        }
    }
}
