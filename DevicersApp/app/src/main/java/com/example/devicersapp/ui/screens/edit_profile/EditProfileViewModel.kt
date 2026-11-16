package com.example.devicersapp.ui.screens.edit_profile

import android.net.Uri
import androidx.compose.ui.unit.Dp
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.devicersapp.R
import com.example.devicersapp.data.datasource.AccountDeletionRemoteDataSource
import com.example.devicersapp.data.repository.UserRepository
import com.example.devicersapp.data.repository.AuthRepository
import com.example.devicersapp.data.utils.Utils
import com.example.devicersapp.ui.models.UserChanges
import com.example.devicersapp.ui.utils.adaptive.AppWindowSize
import com.example.devicersapp.ui.utils.birthday.birthDateDigits
import com.example.devicersapp.ui.utils.birthday.birthDateDigitsToIso
import com.example.devicersapp.ui.utils.birthday.isoToBirthDateDigits
import com.example.devicersapp.ui.utils.birthday.validateBirthDate
import dagger.hilt.android.lifecycle.HiltViewModel
import java.time.LocalDate
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

/** Carga el perfil de sesión y administra su borrador sin recibir IDs externos. */
@HiltViewModel
class EditProfileViewModel @Inject constructor(
    private val users: UserRepository,
    private val auth: AuthRepository,
    private val deletion: AccountDeletionRemoteDataSource
) : ViewModel() {
    private val _uiState = MutableStateFlow(EditProfileState())
    val uiState = _uiState.asStateFlow()

    init {
        loadProfile()
    }

    /** Ajusta el ancho del formulario sin descartar los campos ni la foto seleccionada. */
    fun onWindowWidthChanged(windowWidth: Dp) {
        val windowSize = AppWindowSize.fromWidth(windowWidth)
        _uiState.update {
            it.copy(
                windowSize = windowSize,
                contentWidthFraction = when (windowSize) {
                    AppWindowSize.Compact -> 1f
                    AppWindowSize.Intermediate -> 0.8f
                    AppWindowSize.Large -> 0.6f
                }
            )
        }
    }

    /** Precarga el formulario desde la fuente seleccionada y permite reintentar una carga fallida. */
    fun loadProfile() {
        _uiState.update {
            it.copy(
                loading = true,
                errorMessageResId = null
            )
        }
        viewModelScope.launch {
            try {
                val profile = users.getAuthenticatedUser()
                _uiState.update {
                    EditProfileState(
                        windowSize = it.windowSize,
                        contentWidthFraction = it.contentWidthFraction,
                        username = profile.username,
                        biography = profile.biography.orEmpty(),
                        birthDate = isoToBirthDateDigits(profile.birthDate),
                        birthDateDisplay = formatBirthDate(isoToBirthDateDigits(profile.birthDate)),
                        email = profile.email,
                        profileImageUrl = profile.profileImageUrl,
                        loading = false,
                        loaded = true
                    )
                }
            } catch (exception: CancellationException) {
                throw exception
            } catch (exception: Exception) {
                _uiState.update {
                    it.copy(
                        loading = false,
                        errorMessageResId = R.string.edit_profile_load_error
                    )
                }
            }
        }
    }

    /** Abre o cierra la confirmación sin descartar el borrador del perfil. */
    fun setDeleteDialogVisible(visible: Boolean) {
        if (_uiState.value.deletingAccount) return
        _uiState.update {
            it.copy(
                showDeleteDialog = visible,
                deletionErrorResId = null
            )
        }
    }

    /** Solicita la eliminación de la sesión actual y sale al confirmar su aceptación. */
    fun deleteAccount(onAccepted: () -> Unit) {
        if (_uiState.value.deletingAccount) return
        _uiState.update {
            it.copy(
                deletingAccount = true,
                deletionErrorResId = null
            )
        }
        viewModelScope.launch {
            try {
                deletion.requestDeletion()
                auth.signOut().getOrThrow()
                onAccepted()
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (error: Exception) {
                _uiState.update {
                    it.copy(
                        deletingAccount = false,
                        showDeleteDialog = false,
                        deletionErrorResId = R.string.delete_account_error
                    )
                }
            }
        }
    }

    /** Actualiza el nombre del borrador sin escribir todavía en Firebase. */
    fun onUsernameChange(username: String) {
        _uiState.update {
            it.copy(
                username = username,
                errorMessageResId = null
            )
        }
    }

    /** Conserva la biografía escrita, incluida una cadena vacía para borrarla. */
    fun onBiographyChange(biography: String) {
        _uiState.update {
            it.copy(
                biography = biography,
                errorMessageResId = null
            )
        }
    }

    /** Guarda solo los dígitos de la fecha; borrarlos todos elimina la fecha al guardar. */
    fun onBirthDateChange(birthDate: String) {
        _uiState.update {
            it.copy(
                birthDate = birthDateDigits(birthDate),
                birthDateDisplay = formatBirthDate(birthDateDigits(birthDate)),
                showBirthDatePicker = false,
                errorMessageResId = null,
                birthDateError = null
            )
        }
    }

    /** Abre o cierra el calendario de nacimiento. */
    fun setBirthDatePickerVisible(visible: Boolean) {
        _uiState.update { it.copy(showBirthDatePicker = visible) }
    }

    private fun formatBirthDate(digits: String): String = if (digits.length == 8) {
        "${digits.substring(0, 2)} / ${digits.substring(2, 4)} / ${digits.substring(4)}"
    } else ""

    /** Previsualiza la selección local; cancelar la edición no sube la foto. */
    fun onPhotoSelected(photo: Uri) {
        _uiState.update {
            it.copy(
                selectedPhoto = photo,
                errorMessageResId = null
            )
        }
    }

    /** Guarda el borrador y comunica el éxito; ante un error conserva los campos y la foto. */
    fun save(onSaved: () -> Unit) {
        val draft = _uiState.value
        if (!draft.loaded) return
        if (draft.username.isBlank()) {
            _uiState.update { it.copy(errorMessageResId = R.string.edit_profile_username_required) }
            return
        }
        validateBirthDate(draft.birthDate, LocalDate.now())?.let { error ->
            _uiState.update { it.copy(birthDateError = error) }
            return
        }
        viewModelScope.launch {
            try {
                val current = users.getAuthenticatedUser()
                val updated = users.saveProfile(
                    current.id,
                    Utils.getCurrentUserId(),
                    UserChanges(
                        username = draft.username.trim(),
                        biography = draft.biography.trim(),
                        // Una cadena vacía le indica al repositorio que borre la fecha guardada.
                        birthDate = birthDateDigitsToIso(draft.birthDate).orEmpty()
                    ),
                    draft.selectedPhoto
                )
                if (draft.selectedPhoto != null) auth.updateProfileImage(checkNotNull(updated.profileImageUrl))
                    .getOrThrow()
            } catch (exception: CancellationException) {
                throw exception
            } catch (exception: Exception) {
                _uiState.update { it.copy(errorMessageResId = R.string.edit_profile_save_error) }
                return@launch
            }
            onSaved()
        }
    }
}
