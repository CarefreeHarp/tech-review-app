package com.example.devicersapp.ui.utils.navigation

import androidx.annotation.DrawableRes
import androidx.annotation.StringRes
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.wrapContentHeight
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.LocalTextStyle
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.devicersapp.R
import com.example.devicersapp.ui.theme.DevicersAppTheme
import com.example.devicersapp.ui.theme.LocalDevicersColors
import com.example.devicersapp.ui.theme.NavigationLabelText
import com.example.devicersapp.ui.theme.SearchControlText
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Spacer
import androidx.compose.material3.Icon

/**
 * Muestra la barra de navegación inferior con forma de óvalo flotante.
 *
 * @param selectedItem Identificador del elemento que representa la pantalla actual.
 * @param modifier Modificador aplicado a la barra.
 * @param onItemClick Acción solicitada al seleccionar un elemento de navegación.
 */
@Composable
fun BottomNavigationBar(
    selectedItem: String,
    modifier: Modifier = Modifier,
    onItemClick: (String) -> Unit = {}
) {
    val colors = LocalDevicersColors.current
    Row(
        modifier = modifier
            .fillMaxWidth()
            .navigationBarsPadding()
            .padding(
                start = 16.dp,
                end = 16.dp,
                bottom = 12.dp
            )
            .height(66.dp)
            // Sin `clip = false` la sombra recorta a los hijos y corta el botón que sobresale.
            .shadow(
                elevation = 10.dp,
                shape = RoundedCornerShape(33.dp),
                clip = false
            )
            .background(
                colors.surface,
                RoundedCornerShape(33.dp)
            )
            .padding(
                start = 8.dp,
                end = 8.dp,
                bottom = 12.dp
            ),
        horizontalArrangement = Arrangement.SpaceBetween,
        // Alinear por la base deja todas las etiquetas sobre una misma línea.
        verticalAlignment = Alignment.Bottom
    ) {
        NavigationItem(
            iconResId = R.drawable.home_icon,
            labelResId = R.string.navigation_home,
            isSelected = selectedItem == "home",
            modifier = Modifier.weight(1f),
            onClick = { onItemClick("home") }
        )

        NavigationItem(
            iconResId = R.drawable.explore_icon,
            labelResId = R.string.navigation_search,
            isSelected = selectedItem == "search",
            modifier = Modifier.weight(1f),
            onClick = { onItemClick("search") }
        )

        CreateNavigationButton(
            isSelected = selectedItem == "create",
            // El botón mide más alto que el óvalo, así que se le permite desbordarlo hacia arriba.
            modifier = Modifier
                .weight(1f)
                .wrapContentHeight(
                    align = Alignment.Bottom,
                    unbounded = true
                ),
            onClick = { onItemClick("create") }
        )

        NavigationItem(
            iconResId = R.drawable.comment_icon,
            labelResId = R.string.chat_title,
            isSelected = selectedItem == "chats",
            modifier = Modifier.weight(1f).testTag("navigation_chats"),
            onClick = { onItemClick("chats") }
        )

        NavigationItem(
            iconResId = R.drawable.profile_icon,
            labelResId = R.string.navigation_profile,
            isSelected = selectedItem == "profile",
            modifier = Modifier.weight(1f),
            onClick = { onItemClick("profile") }
        )
    }
}


/**
 * Muestra el botón central y elevado que inicia la creación de una reseña.
 *
 * @param isSelected Indica si la pantalla de creación es la pantalla actual.
 * @param modifier Modificador aplicado al botón.
 * @param onClick Acción ejecutada al presionar el botón.
 */
@Composable
fun CreateNavigationButton(
    isSelected: Boolean,
    modifier: Modifier = Modifier,
    onClick: () -> Unit = {}
) {
    val colors = LocalDevicersColors.current
    val interactionSource = remember { MutableInteractionSource() }
    Column(
        modifier = modifier,
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Box(
            modifier = Modifier
                .size(54.dp)
                .shadow(
                    elevation = 8.dp,
                    shape = CircleShape
                )
                // El botón conserva siempre el color de acción, esté seleccionado o no.
                .background(
                    colors.primary,
                    CircleShape
                )
                // La navegación cambia de pantalla; no necesita el recuadro temporal de pulsación.
                .clickable(
                    interactionSource = interactionSource,
                    indication = null,
                    onClick = onClick
                ),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                painter = painterResource(R.drawable.create_review_icon),
                contentDescription = stringResource(R.string.navigation_create),
                modifier = Modifier.size(26.dp),
                tint = colors.textOnPrimary
            )
        }
        Spacer(modifier = Modifier.height(3.dp))
        Text(
            text = stringResource(R.string.navigation_create),
            color = if (isSelected) colors.primaryText else colors.textSecondary,
            style = NavigationLabelText
        )
    }
}


/**
 * Muestra un destino individual de la barra de navegación con su ícono y su etiqueta.
 *
 * @param iconResId Recurso del ícono.
 * @param labelResId Recurso de la etiqueta mostrada bajo el ícono.
 * @param isSelected Indica si el elemento está seleccionado.
 * @param modifier Modificador aplicado al elemento.
 * @param onClick Acción ejecutada al presionar el elemento.
 */
@Composable
fun NavigationItem(
    @DrawableRes iconResId: Int,
    @StringRes labelResId: Int,
    isSelected: Boolean,
    modifier: Modifier = Modifier,
    onClick: () -> Unit = {}
) {
    val colors = LocalDevicersColors.current
    val interactionSource = remember { MutableInteractionSource() }
    // El destino activo se distingue solo por color, sin cambiar su tamaño ni su posición.
    val destinationColor = if (isSelected) colors.primaryText else colors.textSecondary

    Column(
        modifier = modifier.clickable(
            interactionSource = interactionSource,
            indication = null,
            onClick = onClick
        ),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Icon(
            painter = painterResource(iconResId),
            contentDescription = null,
            modifier = Modifier.size(24.dp),
            tint = destinationColor
        )
        Spacer(modifier = Modifier.height(3.dp))
        Text(
            text = stringResource(labelResId),
            color = destinationColor,
            style = NavigationLabelText,
            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium
        )
    }
}

/**
 * Muestra una opción visual de filtro con su estado de selección.
 *
 * @param textResId Recurso de texto mostrado en la opción.
 * @param selected Indica si la opción debe aparecer seleccionada.
 * @param modifier Modificador aplicado a la opción.
 */
@Composable
fun FilterChip(
    @StringRes textResId: Int,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    text: String? = null
) {
    val colors = LocalDevicersColors.current
    // La pastilla completa y el borde distinguen la opción activa sin cambiar su tamaño.
    val chipShape = RoundedCornerShape(percent = 50)
    Box(
        modifier = modifier
            .background(
                color = if (selected) colors.selection else colors.surface,
                shape = chipShape
            )
            .border(
                width = 1.dp,
                color = if (selected) colors.selection else colors.border,
                shape = chipShape
            )
            .clickable { onClick() }
            .padding(
                horizontal = 14.dp,
                vertical = 9.dp
            ),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = text ?: stringResource(textResId),
            color = if (selected) colors.textOnSelection else colors.textPrimary,
            style = SearchControlText,
            fontWeight = FontWeight.Bold,
            maxLines = 1
        )
    }
}

/**
 * Muestra una barra de búsqueda reutilizable con una lupa opcional.
 *
 * @param placeholder Recurso de texto mostrado cuando no hay búsqueda.
 * @param backgroundColor Color para el fondo del campo.
 * @param showSearchIcon Indica si debe mostrarse el ícono de lupa.
 * @param keyboardOptions Configuración del teclado mostrada para el tipo de contenido del campo.
 * @param modifier Modificador aplicado al campo.
 */
@Composable
fun SearchBar(
    @StringRes placeholder: Int,
    backgroundColor: Color? = null,
    showSearchIcon: Boolean = false,
    height: Dp = 46.dp,
    modifier: Modifier = Modifier,
    text: String,
    onTextChange: (String) -> Unit,
    keyboardOptions: KeyboardOptions = KeyboardOptions.Default,
    isError: Boolean = false
) {
    val colors = LocalDevicersColors.current
    val resolvedBackgroundColor = backgroundColor ?: colors.background

    BasicTextField(
        value = text,
        onValueChange = onTextChange,
        modifier = modifier
            .fillMaxWidth()
            .height(height)
            .background(
                color = resolvedBackgroundColor,
                shape = RoundedCornerShape(12.dp)
            )
            .border(
                width = 1.dp,
                color = if (isError) colors.error else colors.border,
                shape = RoundedCornerShape(12.dp)
            )
            .padding(horizontal = 14.dp),
        singleLine = true,
        keyboardOptions = keyboardOptions,
        textStyle = LocalTextStyle.current.copy(
            color = colors.textPrimary,
            fontSize = SearchControlText.fontSize
        ),
        decorationBox = { innerTextField ->
            Row(
                modifier = Modifier.fillMaxSize(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                if (showSearchIcon) {
                    Icon(
                        painter = painterResource(R.drawable.explore_icon),
                        contentDescription = null,
                        modifier = Modifier.size(19.dp),
                        tint = colors.textSecondary
                    )
                    Spacer(modifier = Modifier.width(9.dp))
                }

                Box(
                    modifier = Modifier.weight(1f),
                    contentAlignment = Alignment.CenterStart
                ) {
                    if (text.isEmpty()) {
                        Text(
                            text = stringResource(placeholder),
                            color = colors.textSecondary,
                            style = SearchControlText
                        )
                    }
                    innerTextField()
                }
            }
        }
    )
}

/** Muestra una vista previa de la navegación inferior. */
@Composable
@Preview(showBackground = true)
fun BottomNavigationBarPreview() {
    DevicersAppTheme { BottomNavigationBar(selectedItem = "home") }
}

/** Muestra una vista previa de un elemento seleccionado de navegación. */
@Composable
@Preview(showBackground = true)
fun NavigationItemPreview() {
    NavigationItem(
        iconResId = R.drawable.home_icon,
        labelResId = R.string.navigation_home,
        isSelected = true
    )
}

/** Muestra una vista previa del botón elevado de creación. */
@Composable
@Preview(showBackground = true)
fun CreateNavigationButtonPreview() {
    DevicersAppTheme { CreateNavigationButton(isSelected = false) }
}

/** Muestra una vista previa de una opción de filtro seleccionada. */
@Composable
@Preview(showBackground = true)
fun FilterChipPreview() {
    FilterChip(
        R.string.all,
        selected = true,
        onClick = {})
}

/** Muestra una vista previa de la barra de búsqueda. */
@Composable
@Preview(showBackground = true)
fun SearchBarPreview() {
    SearchBar(
        placeholder = R.string.search_product_placeholder,
        backgroundColor = LocalDevicersColors.current.surface,
        showSearchIcon = true,
        text = "",
        onTextChange = {}
    )
}
