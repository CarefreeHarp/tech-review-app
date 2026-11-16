
package com.example.devicersapp.ui.screens.user_preferences.components

import androidx.appcompat.app.AppCompatDelegate
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.core.os.LocaleListCompat
import com.example.devicersapp.R
import com.example.devicersapp.ui.theme.LocalDevicersColors

private data class LanguageOption(
    val code: String,
    val titleResId: Int,
    val flag: String
)

@Composable
fun LanguageSelector(
    modifier: Modifier = Modifier
) {
    val colors = LocalDevicersColors.current

    val selectedLanguage = AppCompatDelegate
        .getApplicationLocales()
        .get(0)
        ?.toLanguageTag()
        ?: "system"

    val languages = listOf(
        LanguageOption(
            "system",
            R.string.language_system,
            "🌐"
        ),
        LanguageOption(
            "es",
            R.string.language_spanish,
            "🇨🇴"
        ),
        LanguageOption(
            "en",
            R.string.language_english,
            "🇺🇸"
        ),
        LanguageOption(
            "fr",
            R.string.language_french,
            "🇫🇷"
        ),
        LanguageOption(
            "zh-Hans",
            R.string.language_chinese,
            "🇨🇳"
        )
    )

    fun changeLanguage(language: String) {
        if (language == selectedLanguage) return

        val locales = if (language == "system") {
            LocaleListCompat.getEmptyLocaleList()
        } else {
            LocaleListCompat.forLanguageTags(language)
        }

        AppCompatDelegate.setApplicationLocales(locales)
    }

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Text(
            text = stringResource(
                R.string.user_preferences_language
            ),
            style = MaterialTheme.typography.titleMedium,
            color = colors.textPrimary
        )

        languages.forEach { option ->
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable {
                        changeLanguage(option.code)
                    }
                    .padding(vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                RadioButton(
                    selected = selectedLanguage == option.code,
                    onClick = {
                        changeLanguage(option.code)
                    }
                )

                Text(
                    text = option.flag,
                    style = MaterialTheme.typography.titleLarge
                )

                Text(
                    text = stringResource(option.titleResId),
                    style = MaterialTheme.typography.bodyLarge,
                    color = colors.textPrimary
                )
            }
        }
    }
}
