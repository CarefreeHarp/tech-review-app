package com.example.devicersapp.ui.utils.birthday

import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.input.OffsetMapping
import androidx.compose.ui.text.input.TransformedText
import androidx.compose.ui.text.input.VisualTransformation
import com.example.devicersapp.R
import com.example.devicersapp.ui.models.BirthDateError
import java.time.DateTimeException
import java.time.LocalDate
import java.time.YearMonth
import java.util.Locale

/** Edad mínima para registrar una fecha de nacimiento; el mensaje de error la recibe como argumento. */
private const val MINIMUM_AGE_YEARS = 13L

/** Límite superior de edad para descartar años mal escritos, como 0200 en lugar de 2000. */
private const val MAXIMUM_AGE_YEARS = 120L

/** Cantidad de dígitos de una fecha completa DDMMAAAA. */
private const val BIRTH_DATE_DIGITS = 8

/**
 * Conserva solo los dígitos que escribe la persona; el formulario guarda la fecha sin separadores.
 *
 * @param input Texto recibido desde el campo.
 * @return Hasta ocho dígitos con el orden DDMMAAAA.
 */
fun birthDateDigits(input: String): String = input.filter(Char::isDigit).take(BIRTH_DATE_DIGITS)

/**
 * Interpreta los ocho dígitos DDMMAAAA como una fecha real del calendario.
 *
 * @param digits Dígitos guardados en el estado del formulario.
 * @return La fecha, o `null` si está incompleta o no existe (por ejemplo, 30 de febrero).
 */
fun birthDateFromDigits(digits: String): LocalDate? {
    if (digits.length != BIRTH_DATE_DIGITS || !digits.all(Char::isDigit)) return null
    return try {
        LocalDate.of(
            digits.substring(4, 8).toInt(),
            digits.substring(2, 4).toInt(),
            digits.substring(0, 2).toInt()
        )
    } catch (invalidDate: DateTimeException) {
        null
    }
}

/**
 * Explica por qué no se admite la fecha escrita; el campo vacío es válido porque es opcional.
 *
 * Las comprobaciones van de la forma al contenido, para que cada mensaje señale el primer problema
 * que la persona debe corregir: fecha incompleta, mes, día, futuro, edad máxima y edad mínima.
 *
 * @param digits Dígitos DDMMAAAA del formulario.
 * @param today Fecha actual con la que se calcula la edad.
 * @return El motivo del rechazo con los datos de su mensaje, o `null` si la fecha se puede guardar.
 */
fun validateBirthDate(digits: String, today: LocalDate): BirthDateError? {
    if (digits.isEmpty()) return null
    if (digits.length != BIRTH_DATE_DIGITS || !digits.all(Char::isDigit)) {
        return BirthDateError(R.string.birth_date_incomplete)
    }
    val day = digits.substring(0, 2).toInt()
    val month = digits.substring(2, 4).toInt()
    val year = digits.substring(4, 8).toInt()
    if (month !in 1..12) return BirthDateError(R.string.birth_date_invalid_month)

    val daysInMonth = YearMonth.of(year, month).lengthOfMonth()
    // El 29 de febrero tiene su propio mensaje porque el problema es el año, no el día.
    if (month == 2 && day == 29 && daysInMonth == 28) {
        return BirthDateError(R.string.birth_date_not_leap_year, listOf(year))
    }
    if (day !in 1..daysInMonth) {
        return BirthDateError(R.string.birth_date_invalid_day, listOf(daysInMonth))
    }

    val birthDate = LocalDate.of(year, month, day)
    if (birthDate.isAfter(today)) return BirthDateError(R.string.birth_date_future)
    // Más de 120 años suele ser un año mal escrito, como 0200 en lugar de 2000.
    if (birthDate.isBefore(today.minusYears(MAXIMUM_AGE_YEARS))) {
        return BirthDateError(R.string.birth_date_too_old, listOf(MAXIMUM_AGE_YEARS.toInt()))
    }
    // plusYears ajusta el 29 de febrero al 28 en años no bisiestos, así que la edad se cumple ese día.
    if (birthDate.plusYears(MINIMUM_AGE_YEARS).isAfter(today)) {
        return BirthDateError(R.string.birth_date_too_young, listOf(MINIMUM_AGE_YEARS.toInt()))
    }
    return null
}

/**
 * Convierte los dígitos del formulario al formato AAAA-MM-DD que se guarda en Firestore.
 *
 * @param digits Dígitos DDMMAAAA del formulario.
 * @return La fecha ISO, o `null` si el campo está vacío o la fecha no es válida.
 */
fun birthDateDigitsToIso(digits: String): String? = birthDateFromDigits(digits)?.toString()

/**
 * Convierte la fecha guardada al contenido del formulario.
 *
 * @param isoDate Fecha AAAA-MM-DD del perfil, o `null` si no tiene.
 * @return Los dígitos DDMMAAAA, o una cadena vacía si la fecha falta o no es válida.
 */
fun isoToBirthDateDigits(isoDate: String?): String {
    val date = try {
        isoDate?.let(LocalDate::parse)
    } catch (invalidDate: DateTimeException) {
        null
    } ?: return ""
    // Locale.ROOT garantiza dígitos ASCII aunque el teléfono use otro sistema numérico.
    return String.format(Locale.ROOT, "%02d%02d%04d", date.dayOfMonth, date.monthValue, date.year)
}

/**
 * Muestra los dígitos DDMMAAAA como DD / MM / AAAA sin guardarlos con separadores.
 *
 * Los separadores solo existen en pantalla, así que el cursor de Compose avanza con normalidad
 * y no se cuelan dígitos en medio de la fecha al escribir.
 */
object BirthDateVisualTransformation : VisualTransformation {

    /** Separador que se dibuja antes del mes y antes del año. */
    private const val SEPARATOR = " / "

    override fun filter(text: AnnotatedString): TransformedText {
        val digits = text.text
        val formatted = buildString {
            digits.forEachIndexed { index, digit ->
                if (index == 2 || index == 4) append(SEPARATOR)
                append(digit)
            }
        }
        return TransformedText(AnnotatedString(formatted), BirthDateOffsetMapping(digits.length))
    }

    /** Traduce las posiciones del cursor entre los dígitos guardados y el texto con separadores. */
    private class BirthDateOffsetMapping(private val digitCount: Int) : OffsetMapping {

        override fun originalToTransformed(offset: Int): Int {
            // Cada separador visible antes del cursor suma tres caracteres en pantalla.
            val separatorsBefore = listOf(2, 4).count { it < offset && it < digitCount }
            return offset + separatorsBefore * SEPARATOR.length
        }

        override fun transformedToOriginal(offset: Int): Int {
            // Un toque sobre un separador deja el cursor junto al dígito que lo precede.
            val original = when {
                offset <= 2 -> offset
                offset <= 5 -> 2
                offset <= 7 -> offset - 3
                offset <= 10 -> 4
                else -> offset - 6
            }
            return original.coerceIn(0, digitCount)
        }
    }
}
