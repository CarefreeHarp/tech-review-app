package com.example.devicersapp.ui.screens.splash.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.example.devicersapp.R
import com.example.devicersapp.ui.models.Holiday
import com.example.devicersapp.ui.theme.DevicersAppTheme
import com.example.devicersapp.ui.theme.LocalDevicersColors
import com.example.devicersapp.ui.utils.authentication.AuthenticationHeader
import com.example.devicersapp.ui.utils.celebration.HolidayAccessory

/**
 * Bienvenida de una festividad: el logo con su adorno, el saludo y el indicador de carga de la sesión.
 *
 * @param holiday Festividad que se celebra hoy.
 * @param modifier Modificador aplicado al contenedor de pantalla completa.
 */
@Composable
fun SplashHolidayGreeting(
    holiday: Holiday,
    modifier: Modifier = Modifier
) {
    val colors = LocalDevicersColors.current
    val loadingDescription = stringResource(R.string.screen_loading)
    Column(
        modifier = modifier
            .fillMaxSize()
            .background(colors.background)
            .padding(horizontal = 24.dp),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        // Reutiliza el logo del Home con el mismo adorno, para que la bienvenida anticipe la decoración.
        AuthenticationHeader(
            logoAccessory = { HolidayAccessory(holiday, Modifier.align(Alignment.TopStart)) }
        )
        Spacer(modifier = Modifier.height(28.dp))
        Text(
            text = stringResource(holiday.greetingResId),
            color = colors.textPrimary,
            style = MaterialTheme.typography.headlineSmall,
            textAlign = TextAlign.Center
        )
        Spacer(modifier = Modifier.height(28.dp))
        CircularProgressIndicator(
            color = colors.primary,
            modifier = Modifier.semantics { contentDescription = loadingDescription }
        )
    }
}

/** Muestra la bienvenida de Navidad. */
@Composable
@Preview(showBackground = true)
fun SplashHolidayGreetingPreview() {
    DevicersAppTheme {
        SplashHolidayGreeting(holiday = Holiday.CHRISTMAS)
    }
}
