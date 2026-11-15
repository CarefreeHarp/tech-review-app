package com.example.devicersapp.ui.models

import androidx.annotation.DrawableRes
import androidx.annotation.StringRes
import com.example.devicersapp.R
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.Month
import java.time.temporal.TemporalAdjusters

/**
 * Festividad que decora la aplicación, con su saludo y sus imágenes.
 *
 * @param nameResId Nombre corto de la festividad, usado en la vista previa del administrador.
 * @param greetingResId Saludo que muestra la bienvenida.
 * @param accessoryResId Adorno que se coloca sobre el logo.
 * @param particleResIds Imágenes que caen en el Home; repetir una imagen la hace más frecuente.
 */
enum class Holiday(
    @param:StringRes val nameResId: Int,
    @param:StringRes val greetingResId: Int,
    @param:DrawableRes val accessoryResId: Int,
    val particleResIds: List<Int>
) {
    CHRISTMAS(
        R.string.holiday_christmas_name,
        R.string.holiday_christmas_greeting,
        R.drawable.holiday_santa_hat,
        listOf(
            R.drawable.particle_snowflake,
            R.drawable.particle_snowflake,
            R.drawable.particle_star_gold
        )
    ),
    NEW_YEAR(
        R.string.holiday_new_year_name,
        R.string.holiday_new_year_greeting,
        R.drawable.holiday_party_hat,
        listOf(
            R.drawable.particle_star_gold,
            R.drawable.confetti_strip,
            R.drawable.confetti_circle,
            R.drawable.confetti_triangle,
            R.drawable.confetti_squiggle
        )
    ),
    HALLOWEEN(
        R.string.holiday_halloween_name,
        R.string.holiday_halloween_greeting,
        R.drawable.holiday_pumpkin,
        listOf(
            R.drawable.particle_bat,
            R.drawable.particle_bat,
            R.drawable.holiday_pumpkin
        )
    ),
    LOVE_AND_FRIENDSHIP(
        R.string.holiday_love_friendship_name,
        R.string.holiday_love_friendship_greeting,
        R.drawable.holiday_heart,
        listOf(
            R.drawable.holiday_heart,
            R.drawable.particle_heart_pink
        )
    )
}

/**
 * Decide qué festividad se celebra en una fecha, o `null` si es un día normal.
 *
 * - Navidad: 25 de diciembre.
 * - Año Nuevo: 1 de enero.
 * - Halloween: del 24 al 31 de octubre.
 * - Amor y Amistad: tercer sábado de septiembre y el domingo siguiente, como se celebra en Colombia.
 *
 * @param date Fecha que se consulta, normalmente la del teléfono.
 */
fun holidayOn(date: LocalDate): Holiday? {
    val month = date.month
    val day = date.dayOfMonth
    return when {
        month == Month.DECEMBER && day == 25 -> Holiday.CHRISTMAS
        month == Month.JANUARY && day == 1 -> Holiday.NEW_YEAR
        month == Month.OCTOBER && day >= 24 -> Holiday.HALLOWEEN
        isLoveAndFriendshipWeekend(date) -> Holiday.LOVE_AND_FRIENDSHIP
        else -> null
    }
}

/** El domingo siguiente al tercer sábado de septiembre siempre cae en septiembre (como máximo el día 22). */
private fun isLoveAndFriendshipWeekend(date: LocalDate): Boolean {
    if (date.month != Month.SEPTEMBER) return false
    val thirdSaturday = date.with(TemporalAdjusters.dayOfWeekInMonth(3, DayOfWeek.SATURDAY))
    return date == thirdSaturday || date == thirdSaturday.plusDays(1)
}
