package ru.aequicor.uikit.motion

import ru.aequicor.uikit.tokens.AuroraInternalApi
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.Box
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.layout.layout
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.unit.constrainHeight
import androidx.compose.ui.unit.dp
import kotlin.math.roundToInt
import ru.aequicor.uikit.theme.Aurora
import ru.aequicor.uikit.tokens.toMillisInt

internal val stageHandoff = CubicBezierEasing(.42f, 0f, .58f, 1f)

@Composable
internal fun handoffDuration() = if (workDuration() == 0) 0 else Aurora.motion.slow.toMillisInt() * 9 / 10

@Stable
internal class WorkSectionMotion(
    val open: Boolean,
    val completing: Boolean,
    val revealResult: Boolean,
    private val amount: State<Float>,
) {
    val progress get() = amount.value
    val present by derivedStateOf { open || progress > 0f }
}

/** A manual action owns its disclosure. Only an automatic completion may
 * fold the events and introduce a new result on the same 360 ms clock. */
@Composable
internal fun workSection(
    open: Boolean,
    running: Boolean = false,
    manual: Boolean = false,
    hasResult: Boolean = false,
    stage: Boolean = false,
): WorkSectionMotion {
    if (stage) LocalMotionFrame.current?.takeIf { it.scenario == "cascade" && "arrow" !in it.properties }?.let {
        return WorkSectionMotion(it.progress > 0f, false, false, rememberUpdatedState(it.progress))
    }
    val target = if (open) 1f else 0f
    val duration = workDuration()
    if (duration == 0) return WorkSectionMotion(open, false, false, rememberUpdatedState(target))
    var wasRunning by remember { mutableStateOf(running) }
    var hadResult by remember { mutableStateOf(hasResult) }
    val completing = remember(open, running, manual) { !open && wasRunning && !running && !manual }
    val showResult = remember(open, running, manual) { completing && !hadResult }
    SideEffect {
        wasRunning = running
        hadResult = hasResult
    }
    val fraction = remember { Animatable(target) }
    val millis = if (completing) handoffDuration() else duration
    LaunchedEffect(target, completing, millis) {
        if (target != fraction.value) {
            fraction.animateTo(target, tween(millis, easing = if (completing) stageHandoff else FastOutSlowInEasing))
        }
    }
    return remember(open, completing, showResult, fraction) {
        WorkSectionMotion(open, completing, showResult, fraction.asState())
    }
}

/** Never fade an entire stage on manual collapse. Clip only its moving edge.
 * A tool's own panel fades with its height. All content is measured at full size. */
@Composable
internal fun WorkDetails(
    section: WorkSectionMotion, fade: Boolean = false, modifier: Modifier = Modifier, content: @Composable () -> Unit,
) {
    if (!section.present) return
    val hidden = if (!section.open) Modifier.clearAndSetSemantics { } else Modifier
    Box(modifier.then(hidden).clipToBounds().layout { measurable, constraints ->
        val body = measurable.measure(constraints)
        val p = section.progress
        val height = constraints.constrainHeight((body.height * p).roundToInt())
        layout(body.width, height) {
            if (fade || section.completing) {
                val y = if (section.completing) -(4.dp.toPx() * (1 - p)).roundToInt() else 0
                body.placeRelativeWithLayer(0, y) { alpha = p }
            } else body.placeRelative(0, 0)
        }
    }) { content() }
}

@Composable
internal fun StageResult(
    section: WorkSectionMotion,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit,
) {
    if (!section.revealResult) {
        content()
        return
    }
    Box(modifier.clipToBounds().layout { measurable, constraints ->
        val result = measurable.measure(constraints)
        val amount = 1f - section.progress
        layout(result.width, constraints.constrainHeight((result.height * amount).roundToInt())) {
            result.placeRelativeWithLayer(0, 0) { alpha = amount }
        }
    }) { content() }
}

/** Scrubbing owns the measured size directly. A second spring would trail the selected frame. */
@Composable
@AuroraInternalApi
fun Modifier.workPreviewSize(): Modifier =
    if (LocalMotionFrame.current != null || workDuration() == 0) this else smoothContentSize()
