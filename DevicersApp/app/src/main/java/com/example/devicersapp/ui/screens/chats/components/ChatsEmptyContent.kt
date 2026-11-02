package com.example.devicersapp.ui.screens.chats.components

import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.example.devicersapp.R
import com.example.devicersapp.ui.theme.DevicersAppTheme
import com.example.devicersapp.ui.theme.LocalDevicersColors

/** Estado vacío con la única acción de descubrir perfiles para iniciar una conversación. */
@Composable
fun ChatsEmptyContent(
    onFindUsers: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = LocalDevicersColors.current
    Column(
        modifier.fillMaxWidth(),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Text(
            stringResource(R.string.chat_empty),
            color = colors.textPrimary,
            style = MaterialTheme.typography.titleMedium
        )
        Spacer(Modifier.height(20.dp))
        Button(
            onClick = onFindUsers,
            modifier = Modifier.testTag("chat_find_users"),
            colors = ButtonDefaults.buttonColors(
                containerColor = colors.primary,
                contentColor = colors.textOnPrimary
            )
        ) {
            Text(stringResource(R.string.chat_find_users))
        }
    }
}

/** Previsualiza la invitación a descubrir usuarios. */
@Preview(showBackground = true)
@Composable
private fun ChatsEmptyContentPreview() {
    DevicersAppTheme { ChatsEmptyContent({}) }
}
