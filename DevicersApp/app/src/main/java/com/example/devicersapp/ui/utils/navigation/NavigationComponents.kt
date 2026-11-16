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
import androidx.compose.ui.text.TextStyle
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
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.offset
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.awaitLongPressOrCancellation
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.changedToUpIgnoreConsumed
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import kotlin.math.roundToInt
import com.example.devicersapp.ui.utils.animation.bounce
import com.example.devicersapp.ui.utils.animation.rememberBounceState
import kotlinx.coroutines.launch

/**
 * Muestra la barra de navegación inferior con forma de óvalo flotante.
 *
 * Además de tocar un destino, se puede mantener presionada la barra y arrastrar el dedo: la cápsula
 * sigue al dedo y, al soltar, se abre el destino que quedó debajo, como en la barra de iOS.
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
    val haptics = LocalHapticFeedback.current
    val density = LocalDensity.current
    // Estado interno del gesto, no de pantalla: posición continua de la cápsula en ranuras mientras
    // el dedo la arrastra. Se reinicia al cambiar de destino para que la cápsula vuelva a seguir la selección.
    var dragSlot by remember(selectedItem) { mutableStateOf<Float?>(null) }
    var isDragging by remember { mutableStateOf(false) }
    // La acción se lee desde la corrutina del gesto, que vive más que una composición.
    val currentOnItemClick by rememberUpdatedState(onItemClick)
    Box(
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
            // Se reinicia con la selección porque dragSlot también se reinicia: así escribe siempre en el estado vigente.
            .pointerInput(selectedItem) {
                val horizontalPadding = with(density) { 8.dp.toPx() }
                val slotCount = BottomNavigationDestinations.size
                // Convierte la x del dedo en una posición continua de ranura, centrada bajo el dedo.
                fun slotAt(x: Float): Float {
                    val slotWidth = (size.width - horizontalPadding * 2) / slotCount
                    return ((x - horizontalPadding) / slotWidth - 0.5f).coerceIn(0f, slotCount - 1f)
                }
                awaitEachGesture {
                    val down = awaitFirstDown(requireUnconsumed = false)
                    // Un toque corto lo resuelve cada destino; solo una pulsación larga inicia el arrastre.
                    val longPress = awaitLongPressOrCancellation(down.id) ?: return@awaitEachGesture
                    haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                    isDragging = true
                    dragSlot = slotAt(longPress.position.x)
                    var released = false
                    while (true) {
                        val change = awaitPointerEvent().changes.firstOrNull { it.id == down.id } ?: break
                        // Consumir cada cambio, incluido el de soltar, cancela el toque del destino que
                        // quedó bajo el dedo y evita navegar dos veces.
                        change.consume()
                        if (change.changedToUpIgnoreConsumed()) {
                            released = true
                            break
                        }
                        dragSlot = slotAt(change.position.x)
                    }
                    isDragging = false
                    val releasedIndex = dragSlot?.roundToInt()
                    val destination = releasedIndex?.let(BottomNavigationDestinations::get)
                    if (!released || destination == null || destination == selectedItem) {
                        // Sin cambio de destino, la cápsula regresa a la selección actual.
                        dragSlot = null
                    } else {
                        // La cápsula se asienta en la ranura soltada mientras llega la nueva pantalla.
                        dragSlot = releasedIndex.toFloat()
                        currentOnItemClick(destination)
                    }
                }
            }
    ) {
        // El indicador se dibuja primero para quedar detrás de los íconos. Usa el mismo margen
        // horizontal que la fila, así cada una de sus cinco ranuras coincide con un destino.
        NavigationGlassIndicator(
            selectedIndex = BottomNavigationDestinations.indexOf(selectedItem),
            slotCount = BottomNavigationDestinations.size,
            hiddenIndex = BottomNavigationDestinations.indexOf("create"),
            dragSlot = dragSlot,
            isDragging = isDragging,
            modifier = Modifier
                .matchParentSize()
                .padding(horizontal = 8.dp)
        )
        Row(
            modifier = Modifier
                .fillMaxSize()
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
}

/** Destinos de la barra inferior en el orden en que se dibujan; ubica la ranura del indicador. */
private val BottomNavigationDestinations = listOf("home", "search", "create", "chats", "profile")

/**
 * Cápsula de color plano que se desliza detrás del destino activo, con el movimiento líquido de
 * "liquid glass" pero sin brillos, para integrarse con el resto de la app.
 *
 * Sus dos bordes siguen al destino con resortes de distinta rigidez: el que va delante llega primero
 * y el de atrás lo alcanza después, así que durante el viaje la cápsula se estira como una gota y
 * se aplana un poco; al llegar recupera su forma con un ligero rebote.
 *
 * @param selectedIndex Ranura del destino activo; un valor fuera de rango oculta la cápsula.
 * @param slotCount Cantidad de ranuras de igual ancho en la barra.
 * @param hiddenIndex Ranura que ya tiene su propio resalte (el botón crear) y no muestra la cápsula.
 * @param dragSlot Posición continua que reemplaza a la selección: el dedo durante el arrastre o la
 *     ranura soltada mientras llega la nueva pantalla; null cuando la cápsula sigue la selección.
 * @param isDragging Indica que el dedo sostiene la cápsula; la agranda como una lente levantada.
 * @param modifier Modificador aplicado a la capa del indicador.
 */
@Composable
fun NavigationGlassIndicator(
    selectedIndex: Int,
    slotCount: Int,
    modifier: Modifier = Modifier,
    hiddenIndex: Int = -1,
    dragSlot: Float? = null,
    isDragging: Boolean = false
) {
    val colors = LocalDevicersColors.current
    // Al arrastrar, la cápsula sigue al dedo con los mismos resortes, así que se estira tras él.
    val target = dragSlot ?: selectedIndex.coerceIn(0, slotCount - 1).toFloat()
    // El borde rápido marca la dirección del movimiento; el lento produce el estiramiento.
    val fastEdge by animateFloatAsState(
        targetValue = target,
        animationSpec = spring(dampingRatio = 0.7f, stiffness = Spring.StiffnessMediumLow),
        label = "glassFastEdge"
    )
    val slowEdge by animateFloatAsState(
        targetValue = target,
        animationSpec = spring(dampingRatio = 0.8f, stiffness = Spring.StiffnessLow),
        label = "glassSlowEdge"
    )
    // Mientras se arrastra se muestra siempre, incluso al pasar sobre el botón crear.
    val visible = isDragging || (dragSlot ?: selectedIndex.toFloat()).roundToInt().let { slot ->
        slot in 0 until slotCount && slot != hiddenIndex
    }
    val glassAlpha by animateFloatAsState(
        targetValue = if (visible) 1f else 0f,
        animationSpec = tween(220),
        label = "glassAlpha"
    )
    // Al levantarla con el dedo crece un poco, como una lente que se despega de la barra.
    val liftScale by animateFloatAsState(
        targetValue = if (isDragging) 1.08f else 1f,
        animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy, stiffness = Spring.StiffnessMedium),
        label = "glassLift"
    )
    val shape = RoundedCornerShape(26.dp)

    BoxWithConstraints(modifier = modifier) {
        val slotWidth = maxWidth / slotCount
        val start = minOf(fastEdge, slowEdge)
        val end = maxOf(fastEdge, slowEdge) + 1f
        // 0 en reposo y hasta 1 cuando la cápsula abarca dos ranuras; dirige el aplanamiento.
        val stretch = (end - start - 1f).coerceIn(0f, 1f)
        val inset = 4.dp
        Box(
            modifier = Modifier
                .align(Alignment.CenterStart)
                .offset(x = slotWidth * start + inset)
                .width(slotWidth * (end - start) - inset * 2)
                .height(56.dp)
                .graphicsLayer {
                    alpha = glassAlpha
                    scaleX = liftScale
                    scaleY = (1f - 0.14f * stretch) * liftScale
                }
                // Relleno plano con el color de selección de la paleta: burdeos en claro y rosa en oscuro.
                .background(colors.selection.copy(alpha = 0.14f), shape)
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
    // Estado de animación (no de pantalla): el botón se hunde y el "+" gira un cuarto de vuelta.
    val bounceState = rememberBounceState()
    val iconRotation = remember { Animatable(0f) }
    val scope = rememberCoroutineScope()
    val labelColor by animateColorAsState(
        targetValue = if (isSelected) colors.primaryText else colors.textSecondary,
        label = "createLabelColor"
    )
    Column(
        modifier = modifier,
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Box(
            modifier = Modifier
                .bounce(bounceState)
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
                    onClick = {
                        bounceState.bounce()
                        scope.launch {
                            // El resorte poco amortiguado pasa de largo y regresa a 90°. Como el "+" es
                            // simétrico, volver a 0° al terminar no produce ningún salto visible.
                            iconRotation.animateTo(
                                90f,
                                spring(dampingRatio = 0.45f, stiffness = Spring.StiffnessMediumLow)
                            )
                            iconRotation.snapTo(0f)
                        }
                        onClick()
                    }
                ),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                painter = painterResource(R.drawable.create_review_icon),
                contentDescription = stringResource(R.string.navigation_create),
                modifier = Modifier
                    .size(26.dp)
                    .graphicsLayer { rotationZ = iconRotation.value },
                tint = colors.textOnPrimary
            )
        }
        Spacer(modifier = Modifier.height(3.dp))
        Text(
            text = stringResource(R.string.navigation_create),
            color = labelColor,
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
    // El color cambia con una transición para acompañar el deslizamiento de la cápsula de fondo.
    val destinationColor by animateColorAsState(
        targetValue = if (isSelected) colors.primaryText else colors.textSecondary,
        label = "navigationItemColor"
    )
    // El ícono activo crece un poco con rebote; la etiqueta no cambia de tamaño para no mover la fila.
    val iconScale by animateFloatAsState(
        targetValue = if (isSelected) 1.12f else 1f,
        animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy, stiffness = Spring.StiffnessMedium),
        label = "navigationItemIconScale"
    )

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
            modifier = Modifier
                .size(24.dp)
                .graphicsLayer {
                    scaleX = iconScale
                    scaleY = iconScale
                },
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
 * @param placeholderStyle Estilo del texto mostrado cuando el campo está vacío.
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
    isError: Boolean = false,
    placeholderStyle: TextStyle = SearchControlText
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
                            style = placeholderStyle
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

/** Muestra la cápsula de vidrio en reposo sobre la tercera de cinco ranuras. */
@Composable
@Preview(showBackground = true, widthDp = 360, heightDp = 66)
fun NavigationGlassIndicatorPreview() {
    DevicersAppTheme {
        NavigationGlassIndicator(
            selectedIndex = 3,
            slotCount = 5,
            modifier = Modifier.fillMaxSize()
        )
    }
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
