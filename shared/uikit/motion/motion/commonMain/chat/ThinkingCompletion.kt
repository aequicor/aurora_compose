package ru.aequicor.uikit.motion

import ru.aequicor.uikit.tokens.AuroraInternalApi
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.tween
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.text.TextLayoutResult

@AuroraInternalApi
const val ThinkingCompletionScenario = "thinking-completion"

@AuroraInternalApi
val MotionFrame.thinkingTail: Float
    get() = properties.getValue("tailAlpha")

/** Retain only the last committed live preview. A restored event starts at rest. */
private class LivePreview {
    var last: String? = null
}

internal class ThinkingPreview(
    val text: String,
    val followTail: Boolean,
    private val clock: State<Float>? = null,
    private val reveal: WordReveal? = null,
    private val fadeMillis: Int = 1,
) {
    val animateSize get() = followTail || clock != null

    fun ink(layout: () -> TextLayoutResult?): Modifier {
        val time = clock ?: return Modifier
        return if (followTail) Modifier.graphicsLayer { alpha = (-time.value / fadeMillis).coerceIn(0f, 1f) }
        else Modifier.revealFirstLines(layout, checkNotNull(reveal)) { time.value.toLong() }
    }
}

/** Let the last lines disappear before replaying the start with the normal word
 * reveal. Opening the document or starting another run cancels both phases. */
@Composable
internal fun thinkingPreview(
    text: String, streaming: Boolean, folded: Boolean, completed: Boolean,
): ThinkingPreview {
    val live = remember { LivePreview() }
    val duration = wordRevealDuration()
    val frame = LocalMotionFrame.current
    if (frame?.scenario == ThinkingCompletionScenario) {
        // A seek has no preceding live packet. Reconstruct the same clock from
        // the recorded phases and let WordReveal measure the current translation.
        val tail = frame.thinkingTail
        if (tail > 0f) return ThinkingPreview(text, true, rememberUpdatedState(-tail))
        val reveal = remember(duration) { WordReveal("", duration.coerceAtLeast(1)) }
        val elapsed = frame.progress * (duration.coerceAtLeast(1) + reveal.maxDelay.toInt())
        return ThinkingPreview(text, false, rememberUpdatedState(elapsed), reveal)
    }
    val enabled = folded && !streamReduced() && duration > 0 && frame == null
    val replay = remember(streaming, completed, enabled) { enabled && completed && live.last != null }
    if (!replay) {
        observeMotion(ThinkingCompletionScenario) {
            mapOf("tailAlpha" to if (streaming) 1f else 0f, "headReveal" to if (streaming) 0f else 1f)
        }
        SideEffect { live.last = text.takeIf { streaming && enabled && it.isNotBlank() } }
        return ThinkingPreview(text, streaming)
    }

    val fade = (duration * 2 / 3).coerceAtLeast(1)
    val clock = remember { Animatable(-fade.toFloat()) }
    val reveal = remember(duration) { WordReveal("", duration) }
    val end = duration + reveal.maxDelay.toInt()
    observeMotion(ThinkingCompletionScenario) {
        mapOf(
            "tailAlpha" to (-clock.value / fade).coerceIn(0f, 1f),
            "headReveal" to (clock.value / end).coerceIn(0f, 1f),
        )
    }
    LaunchedEffect(clock, duration) {
        // One clock crosses zero without an extra blank frame between animations.
        clock.animateTo(end.toFloat(), tween(end + fade, easing = LinearEasing))
    }
    val fadingOut by remember(clock) { derivedStateOf { clock.value < 0f } }
    val finished by remember(clock, end) { derivedStateOf { clock.value >= end } }
    if (!fadingOut) SideEffect { live.last = null }
    return when {
        finished -> ThinkingPreview(text, false)
        fadingOut -> ThinkingPreview(live.last ?: text, true, clock.asState(), fadeMillis = fade)
        else -> ThinkingPreview(text, false, clock.asState(), reveal)
    }
}
