package com.example.devicersapp.ui.screens.home.components

import androidx.compose.foundation.clickable
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.selection.selectable
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.example.devicersapp.R
import com.example.devicersapp.ui.theme.DevicersAppTheme
import com.example.devicersapp.ui.theme.LocalDevicersColors
import com.example.devicersapp.ui.theme.SearchHeadingText

/** Permite alternar entre los feeds y abrir el mapa desde el encabezado de Home. */
@Composable
fun HomeTabs(
    isForYouSelected: Boolean,
    onForYouClick: () -> Unit,
    onMapClick: () -> Unit,
    onFollowingClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = LocalDevicersColors.current
    val items = listOf(
        Triple(
            R.string.home_tab_for_you,
            R.drawable.for_you_icon,
            onForYouClick
        ),
        Triple(
            R.string.map_title,
            R.drawable.map_icon,
            onMapClick
        ),
        Triple(
            R.string.home_tab_following,
            R.drawable.following_icon,
            onFollowingClick
        )
    )
    Row(
        modifier = modifier.fillMaxWidth()
    ) {
        items.forEachIndexed { index,
            item ->
            val selected = (index == 0 && isForYouSelected) || (index == 2 && !isForYouSelected)
            Column(
                modifier = Modifier
                    .weight(1f)
                    .testTag(if (index == 0) "home_tab_for_you" else if (index == 2) "home_tab_following" else "home_tab_map")
                    .then(
                        // Los feeds son pestañas y comunican cuál está activa a TalkBack y a las pruebas;
                        // el mapa abre otra pantalla, así que se anuncia como botón y no como pestaña.
                        if (index == 1) {
                            Modifier.clickable(
                                role = Role.Button,
                                onClick = item.third
                            )
                        } else {
                            Modifier.selectable(
                                selected = selected,
                                role = Role.Tab,
                                onClick = item.third
                            )
                        }
                    ),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text(
                    text = stringResource(item.first),
                    color = if (selected) colors.textPrimary else colors.textSecondary,
                    style = SearchHeadingText
                )
                Spacer(modifier = Modifier.height(4.dp))
                Icon(
                    painter = painterResource(item.second),
                    contentDescription = null,
                    tint = if (selected) colors.primary else colors.textSecondary,
                    modifier = Modifier.size(20.dp)
                )
                Spacer(modifier = Modifier.height(4.dp))
                if (selected) {
                    Spacer(
                        modifier = Modifier
                            .width(44.dp)
                            .height(3.dp)
                            .background(colors.primary)
                    )
                }
            }
        }
    }
}

/** Presenta las tres opciones de navegación del encabezado principal. */
@Preview(showBackground = true)
@Composable
fun HomeTabsPreview() {
    DevicersAppTheme {
        HomeTabs(
            isForYouSelected = true,
            onForYouClick = {},
            onMapClick = {},
            onFollowingClick = {}
        )
    }
}
