package ru.aequicor.uikit.motion

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.runtime.Composable
import androidx.compose.runtime.State
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.layout.layout
import androidx.compose.ui.unit.constrainHeight
import androidx.compose.ui.util.lerp

/** The preview and expanded panel share a document and a single clock. */
@Composable
internal fun reasoningProgress(expanded: Boolean): State<Float> {
    val target = if (expanded) 1f else 0f
    val duration = workDuration()
    if (duration == 0) return rememberUpdatedState(target)
    val expansion = remember { Animatable(target) }
    LaunchedEffect(target, duration) {
        if (expansion.value != target) expansion.animateTo(target, tween(duration))
    }
    return expansion.asState()
}

/** Interpolate measured endpoints. A changing line break in the animated
 * typography must never resize the next event in the middle of a transition. */
internal fun Modifier.reasoningViewport(
    amount: Float,
    previewHeight: (width: Int) -> Int,
    fullHeight: (width: Int) -> Int,
) = clipToBounds().layout { measurable, constraints ->
    val body = measurable.measure(constraints.copy(minHeight = 0))
    val height = if (amount == 1f) body.height else {
        val preview = previewHeight(body.width).coerceAtMost(body.height)
        if (amount == 0f) preview else lerp(preview, fullHeight(body.width), amount)
    }
    layout(body.width, constraints.constrainHeight(height)) {
        body.placeRelative(0, 0)
    }
}
