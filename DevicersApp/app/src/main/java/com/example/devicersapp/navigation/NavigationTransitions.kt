package com.example.devicersapp.navigation

import androidx.compose.animation.AnimatedContentTransitionScope
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.slideOutVertically
import androidx.navigation.NavBackStackEntry

/*
 * Transiciones entre pantallas del NavHost, según el tipo de destino:
 *
 * A. Pestañas de la barra inferior: fundido con un leve zoom de entrada ("fade through" de Material),
 *    porque son secciones del mismo nivel y deslizar sugeriría que una está dentro de otra.
 * B. Detalles (reseña, producto, perfil ajeno, chat, actividad...): la pantalla nueva entra desde la
 *    derecha y la anterior se corre solo una cuarta parte y se desvanece un poco, como en iOS.
 * C. Formularios: suben desde abajo como una hoja y bajan al cerrarse; la pantalla de origen se
 *    queda quieta debajo.
 */

/** Destinos de la barra inferior; entre ellos se usa el fundido de pestañas. */
private val TabRoutes = setOf(
    AppDestination.Home.route,
    AppDestination.SearchProduct.route,
    AppDestination.CreateReview.route,
    AppDestination.Chats.route,
    AppDestination.OwnProfile.route
)

/** Formularios que se presentan como una hoja que sube desde abajo. */
private val FormRoutes = setOf(
    AppDestination.RateProduct.route,
    AppDestination.RequestProduct.route,
    AppDestination.EditProfile.route,
    AppDestination.EditReview.route,
    AppDestination.ProductForm.route
)

/** Duración de la salida en el fundido de pestañas; corta para que la nueva sección llegue pronto. */
private const val TAB_FADE_OUT_MILLIS = 90

/** Duración de la entrada en el fundido de pestañas; empieza cuando la anterior ya se fue. */
private const val TAB_FADE_IN_MILLIS = 210

/** Duración del deslizamiento al entrar o salir de un detalle. */
private const val DETAIL_SLIDE_MILLIS = 320

/** Duración de la hoja que sube o baja con un formulario. */
private const val FORM_SLIDE_MILLIS = 360

/** Parte del ancho que se corre la pantalla de fondo al abrir un detalle, para dar profundidad. */
private const val DETAIL_PARALLAX_FRACTION = 4

/** Opacidad de la pantalla de fondo mientras el detalle la cubre. */
private const val DETAIL_BACKGROUND_ALPHA = 0.6f

/** Ruta base sin argumentos: "review/{reviewId}" y "profile?deleteReviewId=..." quedan en "review" y "profile". */
private fun NavBackStackEntry.baseRoute(): String? =
    destination.route?.substringBefore('/')?.substringBefore('?')

private fun NavBackStackEntry.isTab(): Boolean = baseRoute() in TabRoutes

private fun NavBackStackEntry.isForm(): Boolean = baseRoute() in FormRoutes

/** Entrada al navegar hacia adelante. */
fun AnimatedContentTransitionScope<NavBackStackEntry>.devicersEnterTransition(): EnterTransition = when {
    // A: al tocar un destino de la barra inferior, venga de donde venga.
    targetState.isTab() -> tabEnter()
    // C: el formulario sube desde abajo.
    targetState.isForm() -> slideInVertically(tween(FORM_SLIDE_MILLIS, easing = FastOutSlowInEasing)) { it } +
        fadeIn(tween(FORM_SLIDE_MILLIS / 2))
    // B: el detalle entra completo desde la derecha.
    else -> slideInHorizontally(tween(DETAIL_SLIDE_MILLIS, easing = FastOutSlowInEasing)) { it }
}

/** Salida de la pantalla de origen al navegar hacia adelante. */
fun AnimatedContentTransitionScope<NavBackStackEntry>.devicersExitTransition(): ExitTransition = when {
    targetState.isTab() -> tabExit()
    // C: el origen se queda quieto debajo mientras la hoja lo cubre.
    targetState.isForm() -> ExitTransition.KeepUntilTransitionsFinished
    // B: el origen se corre un poco y se apaga, como si quedara detrás del detalle.
    else -> slideOutHorizontally(tween(DETAIL_SLIDE_MILLIS, easing = FastOutSlowInEasing)) { -it / DETAIL_PARALLAX_FRACTION } +
        fadeOut(tween(DETAIL_SLIDE_MILLIS), targetAlpha = DETAIL_BACKGROUND_ALPHA)
}

/** Entrada de la pantalla a la que se regresa con Atrás. */
fun AnimatedContentTransitionScope<NavBackStackEntry>.devicersPopEnterTransition(): EnterTransition = when {
    // C: al cerrar un formulario, la pantalla de debajo ya estaba en su sitio.
    initialState.isForm() -> EnterTransition.None
    initialState.isTab() && targetState.isTab() -> tabEnter()
    // B: el fondo vuelve desde su posición corrida y recupera la opacidad.
    else -> slideInHorizontally(tween(DETAIL_SLIDE_MILLIS, easing = FastOutSlowInEasing)) { -it / DETAIL_PARALLAX_FRACTION } +
        fadeIn(tween(DETAIL_SLIDE_MILLIS), initialAlpha = DETAIL_BACKGROUND_ALPHA)
}

/** Salida de la pantalla que se cierra con Atrás. */
fun AnimatedContentTransitionScope<NavBackStackEntry>.devicersPopExitTransition(): ExitTransition = when {
    // C: la hoja baja y se desvanece al final del recorrido.
    initialState.isForm() -> slideOutVertically(tween(FORM_SLIDE_MILLIS, easing = FastOutSlowInEasing)) { it } +
        fadeOut(tween(FORM_SLIDE_MILLIS / 2, delayMillis = FORM_SLIDE_MILLIS / 2))
    initialState.isTab() && targetState.isTab() -> tabExit()
    // B: el detalle sale completo por la derecha.
    else -> slideOutHorizontally(tween(DETAIL_SLIDE_MILLIS, easing = FastOutSlowInEasing)) { it }
}

/** A: la nueva sección aparece con fundido y un zoom de 96 % a 100 % cuando la anterior ya salió. */
private fun tabEnter(): EnterTransition =
    fadeIn(tween(TAB_FADE_IN_MILLIS, delayMillis = TAB_FADE_OUT_MILLIS, easing = LinearOutSlowInEasing)) +
        scaleIn(
            tween(TAB_FADE_IN_MILLIS, delayMillis = TAB_FADE_OUT_MILLIS, easing = LinearOutSlowInEasing),
            initialScale = 0.96f
        )

/** A: la sección anterior se desvanece rápido, sin moverse. */
private fun tabExit(): ExitTransition = fadeOut(tween(TAB_FADE_OUT_MILLIS))
