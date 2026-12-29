package ru.aequicor.uikit.motion

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.interaction.InteractionSource
import androidx.compose.foundation.interaction.PressInteraction
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.luminance
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.filterIsInstance
import ru.aequicor.uikit.theme.Aurora
import ru.aequicor.uikit.tokens.toMillisInt

/** The interaction owner supplies state. Timing, displacement and observation are shared. */
enum class Press(val target: Float) {
    Standard(.97f), Compact(.9f), Surface(.985f);

    @Composable
    fun scale(pressed: Boolean): Float {
        LocalMotionFrame.current?.properties?.get("scale")?.let { return it }
        val scale by animateFloatAsState(
            targetValue = if (pressed) target else 1f,
            animationSpec = Aurora.motion.gentleSpring,
            label = "press",
        )
        observeMotion("press") { mapOf("scale" to scale) }
        return scale
    }
}

@Composable
fun surfaceTint(target: Color): Color {
    val tint = animateColorAsState(
        targetValue = target,
        animationSpec = tween(Aurora.motion.fast.toMillisInt()),
        label = "surfaceTint",
    )
    observeMotion("hover") { mapOf("luminance" to tint.value.luminance()) }
    return tint.value
}

/**
 * A tap can start and end between two frames. Keep its visual pulse even when
 * there was no composition in the pressed state. Never delay the actual click.
 */
@Composable
fun Modifier.surfacePress(interactions: InteractionSource): Modifier {
    val inspected = LocalMotionFrame.current?.properties?.get("scale")
    val scale = remember(interactions) { Animatable(1f) }
    val motion = Aurora.motion
    val target = Press.Surface.target
    LaunchedEffect(interactions, motion) {
        val release = spring(
            stiffness = motion.gentleSpring.stiffness,
            dampingRatio = motion.gentleSpring.dampingRatio,
            // The default float threshold is large relative to a 1.5% movement.
            visibilityThreshold = .0001f,
        )
        suspend fun compress() {
            val remaining = ((scale.value - target) / (1f - target)).coerceIn(0f, 1f)
            val duration = (motion.fast.toMillisInt() * remaining / 2).toInt()
            if (duration > 0) scale.animateTo(target, tween(duration, easing = motion.enterEasing))
        }
        interactions.interactions.filterIsInstance<PressInteraction>().collectLatest { event ->
            when (event) {
                is PressInteraction.Press -> compress()
                is PressInteraction.Release -> {
                    compress()
                    scale.animateTo(1f, release)
                }
                is PressInteraction.Cancel -> scale.animateTo(1f, release)
            }
        }
    }
    observeMotion("press") { mapOf("scale" to scale.value) }
    return graphicsLayer {
        // Keep the header anchored as the bottom edge moves.
        transformOrigin = TransformOrigin(.5f, 0f)
        scaleX = inspected ?: scale.value
        scaleY = inspected ?: scale.value
    }
}
