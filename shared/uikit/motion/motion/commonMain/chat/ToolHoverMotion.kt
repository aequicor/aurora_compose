package ru.aequicor.uikit.motion

import androidx.compose.animation.core.*
import androidx.compose.runtime.*
import kotlin.math.abs
import kotlin.math.roundToInt
import kotlinx.coroutines.delay
import ru.aequicor.uikit.theme.Aurora
import ru.aequicor.uikit.tokens.toMillisInt

/** Allocate horizontal space first, then reveal the status and arrow. Running the
 * same timeline backwards keeps a title from colliding with a fading control. */
internal class ToolHover(private val phase: (Int) -> Float) {
    val slot get() = phase(0)
    val ink get() = phase(1)
    constructor(slot: Float, ink: Float) : this({ if (it == 0) slot else ink })
}

@Composable
private fun smallChangeMillis() = Aurora.motion.fast.toMillisInt() * 6 / 7

@Composable
internal fun workArrow(expanded: Boolean, reasoning: State<Float>? = null): State<Float> {
    // The reasoning caption and its chevron follow the same measured progress.
    if (reasoning != null) return remember(reasoning) { derivedStateOf { -90f * (1f - reasoning.value) } }
    val goal = if (expanded) 0f else -90f
    val millis = smallChangeMillis()
    return if (millis == 0) rememberUpdatedState(goal) else
        animateFloatAsState(goal, tween(millis), label = "work arrow")
}

@Composable
internal fun stageHoverAlpha(visible: Boolean): State<Float> {
    val target = if (visible) 1f else 0f
    val millis = smallChangeMillis()
    return if (millis == 0) rememberUpdatedState(target) else
        animateFloatAsState(target, tween(millis), label = "work stage controls")
}

@Composable
internal fun toolHover(visible: Boolean): ToolHover {
    LocalMotionFrame.current?.takeIf { it.scenario == "chat-tool" }?.let { frame ->
        return ToolHover(frame.properties["reveal"] ?: frame.progress, frame.properties["alpha"] ?: frame.progress)
    }
    val target = if (visible) 1f else 0f
    val duration = smallChangeMillis()
    if (duration == 0) return ToolHover(target, target)
    val progress = remember { Animatable(target) }
    LaunchedEffect(target, duration) {
        val remaining = (2 * duration * abs(target - progress.value)).roundToInt()
        progress.animateTo(target, tween(remaining, easing = LinearEasing))
    }
    val hover = remember(progress) {
        ToolHover { index -> FastOutSlowInEasing.transform((progress.value * 2f - index).coerceIn(0f, 1f)) }
    }
    observeMotion("chat-tool") { mapOf("reveal" to hover.slot, "alpha" to hover.ink) }
    return hover
}

@Composable
internal fun copyFeedback(generation: Int): Boolean {
    var shown by remember(generation) { mutableStateOf(generation > 0) }
    if (shown) LaunchedEffect(generation) {
        delay(1800)
        shown = false
    }
    return shown
}

@Composable
internal fun workTooltipVisible(active: Boolean): Boolean {
    var visible by remember { mutableStateOf(false) }
    LaunchedEffect(active) {
        if (active && !visible) delay(600)
        if (!active && visible) delay(180)
        visible = active
    }
    return visible
}
