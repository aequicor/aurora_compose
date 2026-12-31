package ru.aequicor.uikit.motion

import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.Column
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.layout
import androidx.compose.ui.unit.constrainHeight
import kotlin.math.roundToInt
import ru.aequicor.uikit.theme.Aurora
import ru.aequicor.uikit.tokens.toMillisInt

/** Each new event gets its own clock. Drawing three segments in order keeps the
 * timeline continuous, even if a single revision appends several calls. */
@Stable
internal class WorkArrival {
    val line = Animatable(0f)
    val ink = Animatable(0f)
    val tail get() = (3f * line.value).coerceIn(0f, 1f)
    val gap get() = (3f * line.value - 1f).coerceIn(0f, 1f)
    val marker get() = (3f * line.value - 2f).coerceIn(0f, 1f)
    val done by derivedStateOf { ink.value >= 1f }
}

@Composable
internal fun rememberWorkArrival(enter: Boolean): WorkArrival? {
    val speed = Aurora.motion.fast.toMillisInt()
    val arrival = remember { if (enter && speed > 0) WorkArrival() else null } ?: return null
    if (speed == 0 || arrival.done) return null
    LaunchedEffect(arrival, speed) {
        arrival.line.animateTo(1f, tween(speed * 16 / 35, easing = LinearEasing))
        arrival.ink.animateTo(1f, tween(speed * 6 / 7))
    }
    return arrival
}

@Composable
internal fun WorkEventSlot(
    motion: WorkArrival?, streamingThought: Boolean, content: @Composable () -> Unit,
) {
    val speed = Aurora.motion.fast.toMillisInt()
    var hadStream by remember { mutableStateOf(streamingThought) }
    if (streamingThought && !hadStream) SideEffect { hadStream = true }
    // Keep the same size animator while a live preview becomes a finished
    // document. Later manual toggles already have a disclosure animation.
    val animate = streamingThought || hadStream
    if (hadStream && !streamingThought) LaunchedEffect(speed) {
        if (speed > 0) kotlinx.coroutines.delay(speed.toLong())
        hadStream = false
    }
    val arrival = if (motion == null) Modifier else Modifier.clipToBounds().layout { child, constraints ->
        val body = child.measure(constraints)
        val h = (body.height * motion.line.value).roundToInt()
        layout(body.width, constraints.constrainHeight(h)) { body.placeRelative(0, 0) }
    }
    val growth = if (animate && speed > 0) {
        Modifier.animateContentSize(tween(speed * 6 / 7), Alignment.TopStart)
    } else Modifier
    Column(arrival.then(growth)) { content() }
}

internal fun Modifier.eventInk(arrival: WorkArrival?) =
    if (arrival == null) this else graphicsLayer { alpha = arrival.ink.value }
