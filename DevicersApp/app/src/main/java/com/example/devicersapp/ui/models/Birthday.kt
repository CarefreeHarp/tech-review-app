package com.example.devicersapp.ui.models

import java.time.DateTimeException
import java.time.LocalDate
import java.time.Month

/**
 * Indica si hoy se celebra el cumpleaños de una persona según su fecha de nacimiento.
 *
 * Quien nació el 29 de febrero celebra el 28 en los años no bisiestos, para no quedarse sin
 * felicitación tres de cada cuatro años.
 *
 * @param birthDate Fecha de nacimiento AAAA-MM-DD, o `null` si el perfil no la tiene.
 * @param today Fecha actual del teléfono.
 * @return `true` solo si el día y el mes coinciden con hoy; una fecha ausente o mal formada nunca celebra.
 */
fun isBirthday(birthDate: String?, today: LocalDate): Boolean {
    val birth = try {
        birthDate?.let(LocalDate::parse)
    } catch (invalidDate: DateTimeException) {
        null
    } ?: return false

    val isLeapDayBirth = birth.month == Month.FEBRUARY && birth.dayOfMonth == 29
    if (isLeapDayBirth && !today.isLeapYear) {
        return today.month == Month.FEBRUARY && today.dayOfMonth == 28
    }
    return birth.month == today.month && birth.dayOfMonth == today.dayOfMonth
}

/**
 * Indica si hoy, según la fecha y la zona horaria del teléfono, es el cumpleaños de una persona.
 *
 * Es el único punto que usan las insignias públicas, para que todas las pantallas coincidan en el día.
 *
 * @param birthDate Fecha de nacimiento AAAA-MM-DD, o `null` si el perfil no la tiene.
 */
fun isBirthdayToday(birthDate: String?): Boolean = isBirthday(birthDate, LocalDate.now())
