package ru.aequicor.uikit.motion

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.VisibilityThreshold
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.layout
import androidx.compose.ui.unit.IntSize
import ru.aequicor.uikit.theme.Aurora
import ru.aequicor.uikit.tokens.toMillisInt

/** Animate the measured footprint, so the parent and following siblings see the same size. */
@Composable
fun Modifier.smoothContentSize(): Modifier {
    val spec = Aurora.motion.gentleSpring
    return animateContentSize(
        animationSpec = spring(
            dampingRatio = spec.dampingRatio,
            stiffness = spec.stiffness,
            visibilityThreshold = IntSize.VisibilityThreshold,
        ),
    )
}

/** Keep outgoing details visible for the fade. The enclosing surface owns resizing. */
@Composable
internal fun FadeDetails(visible: Boolean, content: @Composable () -> Unit) {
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
