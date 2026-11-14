package com.example.devicersapp.ui.utils.form

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.composed
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.dp
import androidx.compose.foundation.layout.offset
import androidx.compose.ui.unit.IntOffset
import kotlinx.coroutines.launch
import kotlin.math.roundToInt

/** Anima el botón al mostrar un error y al repetir un intento mientras el error sigue visible. */
fun Modifier.errorShake(hasError: Boolean): Modifier = composed {
    val offset = remember { Animatable(0f) }
    val scope = rememberCoroutineScope()
    val distance = with(LocalDensity.current) { 8.dp.toPx() }
    suspend fun shake() {
        offset.snapTo(0f)
        listOf(-distance, distance, -distance * 0.75f, distance * 0.75f, 0f).forEach { position ->
            offset.animateTo(position, animationSpec = tween(55))
        }
    }
    LaunchedEffect(hasError) {
        if (hasError) shake()
    }
    this
        .offset { IntOffset(offset.value.roundToInt(), 0) }
        .pointerInput(hasError) {
            awaitPointerEventScope {
                while (true) {
                    val event = awaitPointerEvent(PointerEventPass.Initial)
                    if (hasError && event.changes.any { it.previousPressed && !it.pressed }) {
                        scope.launch { shake() }
                    }
                }
            }
        }
}
