package com.example.devicersapp.ui.utils.search

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.example.devicersapp.R
import com.example.devicersapp.ui.theme.DevicersAppTheme
import com.example.devicersapp.ui.theme.LocalDevicersColors
import com.example.devicersapp.ui.theme.SearchControlText
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneOffset
import java.time.format.DateTimeFormatter

/**
 * Presenta la fecha de lanzamiento y permite elegirla mediante un calendario compartido.
 *
 * @param launchDate Fecha seleccionada, en formato día, mes y año.
 * @param showPicker Indica si el calendario está abierto.
 * @param onOpen Solicita abrir el calendario.
 * @param onDismiss Solicita cerrarlo sin cambiar la fecha.
 * @param onDateChange Comunica la fecha elegida o una cadena vacía al quitarla.
 * @param modifier Modificador aplicado al campo.
 * @param isError Indica si el campo debe resaltar una fecha inválida.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ReleaseDatePicker(
    launchDate: String,
    showPicker: Boolean,
    onOpen: () -> Unit,
    onDismiss: () -> Unit,
    onDateChange: (String) -> Unit,
    modifier: Modifier = Modifier,
    isError: Boolean = false
) {
    val colors = LocalDevicersColors.current
    val formatter = DateTimeFormatter.ofPattern("dd / MM / uuuu")

    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(42.dp)
            .background(
                color = colors.surface,
                shape = RoundedCornerShape(12.dp)
            )
            .border(
                width = 1.dp,
                color = if (isError) colors.error else colors.border,
                shape = RoundedCornerShape(12.dp)
            )
            .clickable(onClick = onOpen)
            .padding(horizontal = 14.dp),
        contentAlignment = Alignment.CenterStart
    ) {
        Text(
            text = launchDate.ifEmpty { stringResource(R.string.launch_date_placeholder) },
            color = if (launchDate.isEmpty()) colors.textSecondary else colors.textPrimary,
            style = SearchControlText
        )
    }

    if (showPicker) {
        // El selector representa los días en UTC; usar la misma zona evita desplazar la fecha.
        val initialDateMillis = runCatching {
            LocalDate.parse(launchDate, formatter).atStartOfDay(ZoneOffset.UTC).toInstant().toEpochMilli()
        }.getOrNull()
        val pickerState = rememberDatePickerState(
            initialSelectedDateMillis = initialDateMillis,
            yearRange = 1..9999
        )
        DatePickerDialog(
            onDismissRequest = onDismiss,
            confirmButton = {
                TextButton(
                    onClick = {
                        pickerState.selectedDateMillis?.let { millis ->
                            val date = Instant.ofEpochMilli(millis).atZone(ZoneOffset.UTC).toLocalDate()
                            onDateChange(date.format(formatter))
                        }
                    },
                    enabled = pickerState.selectedDateMillis != null
                ) {
                    Text(
                        text = stringResource(R.string.request_date_confirm),
                        color = colors.primaryText
                    )
                }
            },
            dismissButton = {
                if (launchDate.isNotEmpty()) {
                    TextButton(onClick = { onDateChange("") }) {
                        Text(
                            text = stringResource(R.string.request_date_clear),
                            color = colors.primaryText
                        )
                    }
                }
                TextButton(onClick = onDismiss) {
                    Text(
                        text = stringResource(R.string.request_date_cancel),
                        color = colors.primaryText
                    )
                }
            }
        ) {
            DatePicker(
                state = pickerState,
                title = {
                    Text(
                        text = stringResource(R.string.request_date_select),
                        modifier = Modifier.padding(24.dp),
                        color = colors.textPrimary
                    )
                },
                showModeToggle = false
            )
        }
    }
}

/** Previsualiza el campo de fecha de la solicitud. */
@Preview(showBackground = true)
@Composable
fun ReleaseDatePickerPreview() {
    DevicersAppTheme {
        ReleaseDatePicker(
            launchDate = "",
            showPicker = false,
            onOpen = {},
            onDismiss = {},
            onDateChange = {}
        )
    }
}
