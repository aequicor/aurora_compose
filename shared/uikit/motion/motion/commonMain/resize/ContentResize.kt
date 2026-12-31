package ru.aequicor.uikit.motion

import ru.aequicor.uikit.tokens.AuroraInternalApi
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.VisibilityThreshold
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.unit.dp
import androidx.compose.foundation.layout.Box
import androidx.compose.ui.draw.clipToBounds
import kotlin.math.roundToInt
import androidx.compose.ui.layout.layout
import androidx.compose.ui.unit.IntSize
import ru.aequicor.uikit.theme.Aurora
import ru.aequicor.uikit.tokens.toMillisInt

/** Animate the measured footprint, so the parent and following siblings see the same size. */
@Composable
fun Modifier.smoothContentSize(alignment: Alignment = Alignment.TopStart): Modifier {
    if (LocalMotionFrame.current?.scenario == "press-expand") return this
    val spec = Aurora.motion.gentleSpring
    return animateContentSize(
        alignment = alignment,
        animationSpec = spring(
            dampingRatio = spec.dampingRatio,
            stiffness = spec.stiffness,
            visibilityThreshold = IntSize.VisibilityThreshold,
        ),
    )
}

/** Keep outgoing details visible for the fade. The enclosing surface owns resizing. */
@Composable
@AuroraInternalApi
fun FadeDetails(visible: Boolean, content: @Composable () -> Unit) {
    val frame = LocalMotionFrame.current
    if (frame?.scenario == "press-expand") {
        // Measure in the current locale, rather than forcing the recording's pixel height.
        if (frame.progress > 0f) {
            Box(Modifier.clipToBounds().layout { measurable, constraints ->
                val child = measurable.measure(constraints)
                layout(child.width, (child.height * frame.progress).roundToInt()) {
                    child.placeRelativeWithLayer(0, 0) { alpha = frame.progress }
                }
            }) { content() }
        }
        return
    }
    val duration = Aurora.motion.fast.toMillisInt()
    AnimatedVisibility(
        visible = visible,
        // Release layout space immediately, but keep drawing the outgoing content
        // inside the animated, clipped bounds until its fade completes.
        modifier = Modifier.layout { measurable, constraints ->
            val child = measurable.measure(constraints)
            val width = if (visible) child.width else constraints.minWidth
            val height = if (visible) child.height else constraints.minHeight
            layout(width, height) { child.placeRelative(0, 0) }
        },
        enter = fadeIn(tween(duration)),
        exit = fadeOut(tween(duration)),
    ) {
        content()
    }
}

/** The recording gives the label's Y coordinate relative to its own capture window. */
@Composable
@AuroraInternalApi
fun Modifier.inspectedLabel(floating: Boolean): Modifier {
    val frame = LocalMotionFrame.current?.takeIf { it.scenario == "focus" } ?: return this
    return graphicsLayer {
        val rest = if (floating) 1f else 0f
        translationY = (rest - frame.progress) * 8.dp.toPx()
        transformOrigin = TransformOrigin(0f, 0f)
        scaleX = (1f - .25f * frame.progress) / (1f - .25f * rest)
        scaleY = scaleX
    }
}
