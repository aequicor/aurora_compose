package ru.aequicor.uikit.motion

import androidx.compose.animation.core.*
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.runtime.*
import androidx.compose.ui.MotionDurationScale
import kotlin.math.PI
import kotlin.math.sin
import kotlinx.coroutines.launch
import ru.aequicor.uikit.theme.Aurora
import ru.aequicor.uikit.tokens.toMillisInt

// Stretch the lazy list's damped approach to the target without changing gesture or feed speed.
private class TailScrollScale(private val platform: MotionDurationScale?) : MotionDurationScale {
    override val scaleFactor get() = (platform?.scaleFactor ?: 1f) * 1.3f
}

/** The reversed feed keeps the newest row at index zero, including while new rows arrive. */
@Composable
internal fun rememberChatTailScroll(list: LazyListState): () -> Unit {
    val scope = rememberCoroutineScope()
    val scrollScale = remember(scope) { TailScrollScale(scope.coroutineContext[MotionDurationScale]) }
    val animate = Aurora.motion.normal.inWholeMilliseconds > 0
    return {
        scope.launch(scrollScale) {
            if (animate) list.animateScrollToItem(0) else list.scrollToItem(0)
        }
    }
}

internal class WorkingBubbleMotion(private val morph: State<Float>, private val cycle: State<Float>) {
    val arrow get() = morph.value

    // The three short pulses share a clock, with a quiet interval between waves.
    fun lift(index: Int): Float {
        val local = ((cycle.value - index * .15f) / .32f).coerceIn(0f, 1f)
        return sin(PI * local).toFloat()
    }
}

@Composable
internal fun workingBubbleMotion(showArrow: Boolean, interacting: Boolean): WorkingBubbleMotion {
    val motion = Aurora.motion
    val frame = LocalMotionFrame.current?.takeIf { it.scenario == "hover" }
    val amount = when {
        showArrow -> rememberUpdatedState(1f)
        frame != null -> rememberUpdatedState(frame.properties["hover"] ?: frame.progress)
        else -> animateFloatAsState(
            if (interacting) 1f else 0f, tween(motion.fast.toMillisInt(), easing = motion.standardEasing),
            label = "Working bubble arrow",
        )
    }
    val period = motion.normal.toMillisInt() * 4
    val phase = when {
        frame != null -> rememberUpdatedState(frame.properties["phase"] ?: 0f)
        showArrow || period == 0 || (interacting && amount.value == 1f) -> rememberUpdatedState(0f)
        else -> rememberInfiniteTransition(label = "Working bubble").animateFloat(
            0f, 1f, infiniteRepeatable(tween(period, easing = LinearEasing)), label = "Dot wave",
        )
    }
    observeMotion("working-bubble") { mapOf("hover" to amount.value, "phase" to phase.value) }
    return remember(amount, phase) { WorkingBubbleMotion(amount, phase) }
}
