package com.example.devicersapp.ui.screens.chat.components

import java.time.LocalDate

import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.example.devicersapp.ui.theme.DevicersAppTheme
import com.example.devicersapp.ui.theme.LocalDevicersColors

/** Encabeza un grupo de mensajes del mismo día; no representa un documento persistido. */
@Composable
fun ChatDayDivider(
    date: String,
    modifier: Modifier = Modifier
) {
    val colors = LocalDevicersColors.current
    Row(
        modifier.fillMaxWidth().padding(vertical = 16.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        HorizontalDivider(
            Modifier.weight(1f),
            color = colors.border
        )
        Text(
            date,
            color = colors.textSecondary,
            style = MaterialTheme.typography.labelSmall
        )
        HorizontalDivider(
            Modifier.weight(1f),
            color = colors.border
        )
    }
}

/** Previsualiza un separador sin consultar mensajes. */
@Preview(showBackground = true)
@Composable
private fun ChatDayDividerPreview() {
    DevicersAppTheme { ChatDayDivider(LocalDate.now().toString()) }
}
