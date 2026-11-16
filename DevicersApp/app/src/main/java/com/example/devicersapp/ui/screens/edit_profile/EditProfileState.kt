package com.example.devicersapp.ui.screens.edit_profile

import android.net.Uri
import androidx.annotation.StringRes
import com.example.devicersapp.ui.models.BirthDateError
import com.example.devicersapp.ui.utils.adaptive.AppWindowSize

/**
 * Contiene todos los valores visibles y el borrador de edición del perfil actual.
 *
 * @param birthDate Dígitos DDMMAAAA de la fecha de nacimiento; vacío significa que el perfil no la tiene.
 * @param birthDateError Motivo por el que no se admitió la fecha al intentar guardar, o `null`.
 */
data class EditProfileState(
    val windowSize: AppWindowSize = AppWindowSize.Compact,
    val contentWidthFraction: Float = 1f,
    val username: String = "",
    val biography: String = "",
    val birthDate: String = "",
    val birthDateDisplay: String = "",
    val showBirthDatePicker: Boolean = false,
    val email: String = "",
    val profileImageUrl: String? = null,
    val selectedPhoto: Uri? = null,
    val loading: Boolean = true,
    val loaded: Boolean = false,
    val showDeleteDialog: Boolean = false,
    val deletingAccount: Boolean = false,
    @param:StringRes val deletionErrorResId: Int? = null,
    @param:StringRes val errorMessageResId: Int? = null,
    val birthDateError: BirthDateError? = null
)
