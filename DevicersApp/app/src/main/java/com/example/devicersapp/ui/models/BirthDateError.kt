package com.example.devicersapp.ui.models

import androidx.annotation.StringRes

/**
 * Motivo por el que no se admite una fecha de nacimiento, listo para mostrarse en pantalla.
 *
 * @param messageResId Mensaje que explica el problema concreto de la fecha.
 * @param formatArgs Valores que completan el mensaje, como los días del mes o la edad mínima.
 */
data class BirthDateError(
    @param:StringRes val messageResId: Int,
    val formatArgs: List<Int> = emptyList()
)
