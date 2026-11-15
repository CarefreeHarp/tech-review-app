package com.example.devicersapp.data.repository

import com.example.devicersapp.data.datasource.CelebrationLocalDataSource
import com.example.devicersapp.ui.models.Holiday
import com.example.devicersapp.ui.models.holidayOn
import java.time.LocalDate

/**
 * Acceso a las celebraciones: marcas locales de saludos, festividad del día y vista previa del administrador.
 * La decisión de qué mostrar en cada pantalla queda en los ViewModels.
 */
class CelebrationRepository(private val local: CelebrationLocalDataSource) {

    /**
     * Recuerda si la lluvia de adornos ya se reprodujo desde que se abrió la app.
     * Vive en memoria a propósito: al cerrar y reabrir la app vuelve a reproducirse una vez.
     */
    private var holidayAnimationPlayed = false

    /** Indica si el usuario ya cerró hoy su saludo de cumpleaños en este teléfono. */
    fun wasBirthdayGreetingShown(userId: Int, today: LocalDate): Boolean =
        local.getBirthdayGreetingShownDate(userId) == today.toString()

    /** Recuerda que el usuario cerró el saludo de hoy, para no repetirlo hasta su próximo cumpleaños. */
    fun markBirthdayGreetingShown(userId: Int, today: LocalDate) {
        local.setBirthdayGreetingShownDate(userId, today.toString())
    }

    /**
     * Festividad que decora la app: la elegida en la vista previa del administrador o, si no hay,
     * la que corresponde a la fecha. Devuelve `null` en un día normal sin vista previa.
     */
    fun currentHoliday(today: LocalDate): Holiday? = getHolidayPreview() ?: holidayOn(today)

    /** Indica si la lluvia de adornos ya se reprodujo en esta apertura de la app. */
    fun wasHolidayAnimationPlayed(): Boolean = holidayAnimationPlayed

    /** Marca la lluvia de adornos como reproducida hasta que la app se cierre. */
    fun markHolidayAnimationPlayed() {
        holidayAnimationPlayed = true
    }

    /** Festividad forzada por la vista previa, o `null` si se sigue la fecha real. */
    fun getHolidayPreview(): Holiday? = local.getHolidayPreview()?.let { name ->
        // Un nombre desconocido, por ejemplo de una versión anterior, se ignora en vez de fallar.
        Holiday.entries.firstOrNull { it.name == name }
    }

    /**
     * Fuerza una festividad en este teléfono, o vuelve a la fecha real con `null`.
     * Permite que la lluvia de adornos caiga otra vez al volver al Home, para verla enseguida.
     */
    fun setHolidayPreview(holiday: Holiday?) {
        local.setHolidayPreview(holiday?.name)
        holidayAnimationPlayed = false
    }

    /** Indica si el administrador está simulando su cumpleaños en este teléfono. */
    fun isBirthdayPreviewEnabled(): Boolean = local.isBirthdayPreviewEnabled()

    /** Activa o desactiva la simulación; al activarla, el saludo vuelve a mostrarse aunque ya se haya cerrado hoy. */
    fun setBirthdayPreviewEnabled(enabled: Boolean) {
        local.setBirthdayPreviewEnabled(enabled)
        if (enabled) local.clearBirthdayGreetingMarks()
    }

    /** Borra la vista previa al cerrar sesión, para que la siguiente cuenta vea la app con su fecha real. */
    fun clearPreview() {
        local.clearPreview()
    }
}
