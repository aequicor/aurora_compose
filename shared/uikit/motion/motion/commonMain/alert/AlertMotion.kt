package ru.aequicor.uikit.motion

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.layout
import androidx.compose.ui.unit.dp
import ru.aequicor.uikit.theme.Aurora
import ru.aequicor.uikit.tokens.AuroraInternalApi
import ru.aequicor.uikit.tokens.toMillisInt
import kotlin.math.roundToInt

private fun ease(value: Float): Float {
    val t = value.coerceIn(0f, 1f)
    return t * t * (3f - 2f * t)
}

private fun opacity(phase: Float) = ease(phase / .78f)

private fun textOpacity(phase: Float) = ease((phase - .28f) / .72f)

private fun scale(phase: Float) = .97f + .03f * ease(phase)

/** Separate layout from paint so the text never reflows while the notice folds away. */
@Composable
@AuroraInternalApi
fun AlertTransition(
    visible: Boolean,
    modifier: Modifier,
    surface: Color,
    content: @Composable () -> Unit,
) {
    val frame = LocalMotionFrame.current
    val recorded = frame?.takeIf { it.scenario == "open" || it.scenario == "close" }
        ?.properties?.get("reveal")
    val progress = ControlMotion.timer(if (visible) 1f else 0f)
    val phase = recorded ?: progress.value
    observeMotion("alert") {
        mapOf("alpha" to opacity(phase), "reveal" to phase, "scale" to scale(phase),
            "titleAlpha" to textOpacity(phase))
    }
    if (phase <= 0f) return
    // The surface expands first. Labels fade in as the space for them becomes available.
    Box(
        modifier.graphicsLayer {
            alpha = opacity(phase)
            scaleX = scale(phase)
            scaleY = scaleX
        }.clip(Aurora.shapes.medium).background(surface).layout { measurable, constraints ->
            val child = measurable.measure(constraints)
            val height = (child.height * ease(phase / .64f)).roundToInt().coerceAtLeast(constraints.minHeight)
            layout(child.width, height) {
                child.placeRelativeWithLayer(0, (height - child.height) / 2) {
                    alpha = textOpacity(phase)
                    translationY = -4.dp.toPx() * (1f - phase)
                }
            }
        },
        propagateMinConstraints = true,
    ) { content() }
}

/** Give the outgoing notice time to fade before showing the demo's restore action. */
@Composable
@AuroraInternalApi
fun Modifier.alertRestore(): Modifier {
    val motion = Aurora.motion
    val ms = motion.normal.toMillisInt()
    if (ms == 0) return this
    val fraction = remember { Animatable(0f) }
    LaunchedEffect(ms) {
        fraction.animateTo(1f, tween(ms / 2, delayMillis = ms / 2, easing = motion.standardEasing))
    }
    return graphicsLayer { alpha = fraction.value }
}
