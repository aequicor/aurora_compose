package ru.aequicor.uikit.motion

import androidx.compose.animation.*
import androidx.compose.animation.core.*
import androidx.compose.runtime.*
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.Dp
import kotlinx.coroutines.delay
import ru.aequicor.uikit.theme.Aurora
import ru.aequicor.uikit.tokens.toMillisInt

/** Presentation clocks for interactive controls. A zero duration never starts a repeating job. */
object ControlMotion {
    private val symmetric = CubicBezierEasing(.42f, 0f, .58f, 1f)

    @Composable
    fun chevron(target: Float, reduced: Boolean = false): State<Float> =
        fraction(target, Aurora.motion.fast.toMillisInt(), Aurora.motion.standardEasing, reduced, "Chevron")

    @Composable
    fun timer(remaining: Float): State<Float> =
        fraction(remaining, Aurora.motion.normal.toMillisInt(), LinearEasing, false, "Countdown")

    @Composable
    fun search(expanded: Boolean): State<Float> =
        fraction(if (expanded) 1f else 0f, Aurora.motion.normal.toMillisInt(), symmetric, false, "Search")

    @Composable
    fun menu(expanded: Boolean, replacesTrigger: Boolean): State<Float> {
        val motion = Aurora.motion
        val duration = if (replacesTrigger) motion.fast else motion.normal
        return fraction(if (expanded) 1f else 0f, duration.toMillisInt(), motion.enterEasing, false, "Menu")
    }

    @Composable
    private fun fraction(target: Float, duration: Int, easing: Easing, reduced: Boolean, label: String): State<Float> {
        if (reduced || duration <= 0) return rememberUpdatedState(target)
        return animateFloatAsState(target, tween(duration, easing = easing), label = label)
    }

    @Composable
    fun thumb(position: Dp, reduced: Boolean = false): State<Dp> {
        val duration = Aurora.motion.fast.toMillisInt()
        if (reduced || duration <= 0) return rememberUpdatedState(position)
        return animateDpAsState(position, tween(duration, easing = Aurora.motion.standardEasing), label = "Thumb")
    }

    @Composable
    fun tint(target: Color): State<Color> {
        val duration = Aurora.motion.fast.toMillisInt()
        if (duration <= 0) return rememberUpdatedState(target)
        return animateColorAsState(target, tween(duration, easing = Aurora.motion.enterEasing), label = "Tone")
    }

    @Composable
    fun progress(): State<Float> = cycle(0f, 1f, .5f, 2.7f, RepeatMode.Reverse, symmetric)

    @Composable
    fun signal(): State<Float> = cycle(.35f, 1f, 1f, 1.625f, RepeatMode.Reverse, Aurora.motion.standardEasing)

    @Composable
    fun rotation(): State<Float> = cycle(0f, 360f, 0f, 2f, RepeatMode.Restart, LinearEasing)

    @Composable
    private fun cycle(
        start: Float, end: Float, idle: Float, factor: Float, repeat: RepeatMode, easing: Easing,
    ): State<Float> {
        val duration = (Aurora.motion.slow.toMillisInt() * factor).toInt()
        if (duration <= 0) return rememberUpdatedState(idle)
        return rememberInfiniteTransition(label = "Progress").animateFloat(
            start, end, infiniteRepeatable(tween(duration, easing = easing), repeat), label = "Phase",
        )
    }

    /** Preserve a short pointer bridge from the trigger to the popup. The dwell time
     * protects incidental movement and is independent of the user's animation scale. */
    @Composable
    fun hint(active: Boolean, available: Boolean): Boolean {
        var visible by remember(available) { mutableStateOf(false) }
        if (available) LaunchedEffect(active) {
            if (active && !visible) {
                delay(600)
                visible = true
            } else if (!active && visible) {
                delay(180)
                visible = false
            }
        }
        return visible
    }

    /** Short work never flashes a spinner. Busy semantics change immediately. */
    @Composable
    fun busyVisible(busy: Boolean): Boolean {
        var visible by remember(busy) { mutableStateOf(false) }
        val delayMs = Aurora.motion.fast.toMillisInt()
        if (busy) LaunchedEffect(delayMs) {
            delay(delayMs.toLong())
            visible = true
        }
        return busy && visible
    }

    @Composable
    fun Details(visible: Boolean, reduced: Boolean = false, content: @Composable () -> Unit) {
        val ms = Aurora.motion.normal.toMillisInt()
        if (reduced || ms <= 0) {
            if (visible) content()
        } else {
            AnimatedVisibility(
                visible = visible,
                enter = fadeIn(tween(ms)) + expandVertically(tween(ms)),
                exit = fadeOut(tween(ms)) + shrinkVertically(tween(ms)),
            ) { content() }
        }
    }

    fun revealFraction(value: Float): Float = FastOutSlowInEasing.transform(value.coerceIn(0f, 1f))

    suspend fun settle(initial: Float, durationMillis: Int, update: (Float) -> Unit) {
        if (durationMillis <= 0) update(0f)
        else Animatable(initial).animateTo(0f, tween(durationMillis, easing = symmetric)) { update(value) }
    }
}

/** Shared highlight for an externally resolved document range. */
class ReferenceHighlight {
    private val opacity = Animatable(0f)
    val alpha: Float get() = opacity.value

    suspend fun show(reduced: Boolean) {
        opacity.snapTo(1f)
        delay(1_200L)
        if (reduced) opacity.snapTo(0f) else opacity.animateTo(0f, tween(300))
    }
}
