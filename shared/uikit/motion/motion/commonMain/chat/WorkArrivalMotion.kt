package ru.aequicor.uikit.motion

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.Column
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.layout
import androidx.compose.ui.unit.constrainHeight
import kotlin.math.roundToInt
import kotlinx.coroutines.delay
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
internal fun rememberWorkArrival(enter: Boolean, followsResult: Boolean = false): WorkArrival? {
    val speed = Aurora.motion.fast.toMillisInt()
    val arrival = remember { if (enter && speed > 0) WorkArrival() else null } ?: return null
    if (speed == 0 || arrival.done) return null
    // A simultaneous summary starts at zero height. Let it become legible
    // on the outgoing stage's clock before drawing the incoming heading.
    val lead = if (followsResult) handoffDuration() * 3 / 5 else 0
    LaunchedEffect(arrival, speed) {
        if (lead > 0) delay(lead.toLong())
        arrival.line.animateTo(1f, tween(speed * 16 / 35, easing = LinearEasing))
        arrival.ink.animateTo(1f, tween(speed * 6 / 7))
    }
    return arrival
}

@Composable
internal fun WorkEventSlot(
    motion: WorkArrival?, content: @Composable () -> Unit,
) {
    Column(Modifier.workArrivalHeight(motion)) { content() }
}

internal fun Modifier.workArrivalHeight(motion: WorkArrival?): Modifier =
    if (motion == null) this else clipToBounds().layout { child, constraints ->
        val body = child.measure(constraints)
        val h = (body.height * motion.line.value).roundToInt()
        layout(body.width, constraints.constrainHeight(h)) { body.placeRelative(0, 0) }
    }

internal fun Modifier.eventInk(arrival: WorkArrival?) =
    if (arrival == null) this else graphicsLayer { alpha = arrival.ink.value }
