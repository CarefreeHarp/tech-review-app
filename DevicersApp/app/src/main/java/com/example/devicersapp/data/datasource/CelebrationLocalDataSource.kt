package com.example.devicersapp.data.datasource

import android.content.Context
import androidx.core.content.edit
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Recuerda en este teléfono qué celebraciones ya se mostraron.
 *
 * Usa SharedPreferences porque son marcas pequeñas y propias del dispositivo: no viajan a Firebase,
 * así que cada teléfono saluda una vez aunque la persona use la app en varios.
 */
@Singleton
class CelebrationLocalDataSource @Inject constructor(
    @param:ApplicationContext private val context: Context
) {
    private val preferences by lazy {
        context.getSharedPreferences(PREFERENCES_NAME, Context.MODE_PRIVATE)
    }

    /** Devuelve el día AAAA-MM-DD en que se cerró el saludo de cumpleaños de ese usuario, o `null`. */
    fun getBirthdayGreetingShownDate(userId: Int): String? =
        preferences.getString(birthdayGreetingKey(userId), null)

    /** Guarda el día en que se cerró el saludo; apply escribe en segundo plano sin bloquear la pantalla. */
    fun setBirthdayGreetingShownDate(userId: Int, date: String) {
        preferences.edit { putString(birthdayGreetingKey(userId), date) }
    }

    /** Olvida los saludos cerrados en este teléfono, para que una simulación vuelva a mostrarlo hoy. */
    fun clearBirthdayGreetingMarks() {
        preferences.edit {
            preferences.all.keys
                .filter { it.startsWith(BIRTHDAY_GREETING_PREFIX) }
                .forEach { key -> remove(key) }
        }
    }

    /** Devuelve el nombre de la festividad elegida en la vista previa, o `null` si se sigue la fecha real. */
    fun getHolidayPreview(): String? = preferences.getString(KEY_HOLIDAY_PREVIEW, null)

    /** Guarda la festividad de la vista previa; `null` vuelve a la fecha real. */
    fun setHolidayPreview(holidayName: String?) {
        preferences.edit {
            if (holidayName == null) remove(KEY_HOLIDAY_PREVIEW) else putString(KEY_HOLIDAY_PREVIEW, holidayName)
        }
    }

    /** Indica si el administrador está simulando su cumpleaños en este teléfono. */
    fun isBirthdayPreviewEnabled(): Boolean = preferences.getBoolean(KEY_BIRTHDAY_PREVIEW, false)

    /** Activa o desactiva la simulación del cumpleaños en este teléfono. */
    fun setBirthdayPreviewEnabled(enabled: Boolean) {
        preferences.edit { putBoolean(KEY_BIRTHDAY_PREVIEW, enabled) }
    }

    /** Borra toda la vista previa; se usa al cerrar sesión para que no la herede otra cuenta. */
    fun clearPreview() {
        preferences.edit {
            remove(KEY_HOLIDAY_PREVIEW)
            remove(KEY_BIRTHDAY_PREVIEW)
        }
    }

    /** La clave incluye el usuario para que dos cuentas en el mismo teléfono tengan su propio saludo. */
    private fun birthdayGreetingKey(userId: Int) = "$BIRTHDAY_GREETING_PREFIX$userId"

    private companion object {
        const val PREFERENCES_NAME = "devicers_celebrations"
        const val BIRTHDAY_GREETING_PREFIX = "birthday_greeting_shown_"
        const val KEY_HOLIDAY_PREVIEW = "preview_holiday"
        const val KEY_BIRTHDAY_PREVIEW = "preview_birthday"
    }
}
