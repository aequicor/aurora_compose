package ru.aequicor.uikit.motion

import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.State
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.layout.layout
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.text.drawText
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.constrainHeight
import androidx.compose.ui.util.lerp
import kotlin.math.roundToInt
import ru.aequicor.uikit.theme.Aurora
import ru.aequicor.uikit.tokens.toMillisInt

/** The preview and expanded panel share a document and a single clock. */
@Composable
internal fun reasoningProgress(expanded: Boolean, activity: Boolean): State<Float> {
    val frame = LocalMotionFrame.current
    if (frame?.scenario == ThinkingCompletionScenario) return rememberUpdatedState(0f)
    if (activity && frame?.scenario == "streaming-text") {
        return rememberUpdatedState(frame.properties["reveal"] ?: frame.progress)
    }
    if (frame?.scenario == "cascade" && "arrow" !in frame.properties) {
        return rememberUpdatedState(frame.progress)
    }
    val target = if (expanded) 1f else 0f
    val duration = workDuration()
    if (duration == 0) return rememberUpdatedState(target)
    val expansion = remember { Animatable(target) }
    LaunchedEffect(target, duration) {
        if (expansion.value != target) expansion.animateTo(target, tween(duration))
    }
    return expansion.asState()
}

/** A completed Markdown paragraph keeps its glyphs while moving from caption to body. */
internal fun reasoningStyle(compact: TextStyle, full: TextStyle, progress: Float): TextStyle =
    androidx.compose.ui.text.lerp(compact, full, progress)

internal fun reasoningInset(compact: Dp, full: Dp, progress: Float): Dp =
    androidx.compose.ui.unit.lerp(compact, full, progress)

/**
 * While caption and body share their text, animate only the height beyond the first
 * two lines. Padding and type are already interpolated at the current progress.
 */
internal fun Modifier.sharedReasoningViewport(
    progress: Float,
    lineLayout: () -> TextLayoutResult?,
): Modifier = clipToBounds().layout { measurable, constraints ->
    val body = measurable.measure(constraints.copy(minHeight = 0, maxHeight = Constraints.Infinity))
    val text = lineLayout()
    val hidden = if (text != null && text.lineCount > 2) {
        (text.size.height - text.getLineBottom(1).roundToInt()).coerceIn(0, body.height)
    } else 0
    val height = constraints.constrainHeight(lerp(body.height - hidden, body.height, progress))
    layout(body.width, height) { body.placeRelative(0, 0) }
}

/**
 * Measure the two endpoints at their final widths. Only the viewport and opacity
 * move. Rewrapping a live paragraph on every frame would jump by whole lines.
 */
@Composable
internal fun Modifier.reasoningViewport(
    amount: Float,
    followTail: Boolean,
    inset: Int,
    animateSize: Boolean = followTail,
    preview: (Int) -> TextLayoutResult,
): Modifier {
    val speed = Aurora.motion.fast.toMillisInt()
    // Stream growth must never chase a disclosure that already owns its height.
    val growth = if (animateSize && amount == 0f && speed > 0 && LocalMotionFrame.current == null) {
        Modifier.animateContentSize(tween(speed * 6 / 7))
    } else Modifier
    var sample: TextLayoutResult? = null
    var origin = 0f
    var compactHeight = 0f
    var compactTop = 0f
    // The preview and document have different wrapping. Never paint the two
    // sets of glyphs over each other, even when seeking a single frame.
    val handoff = .12f
    return then(growth).clipToBounds().drawWithContent {
        if (amount == 0f) clipRect(top = compactTop, bottom = compactHeight) {
            this@drawWithContent.drawContent()
        } else drawContent()
        sample?.let { text ->
            clipRect(top = compactTop, bottom = compactHeight) {
                drawText(text, topLeft = Offset(inset.toFloat(), origin), alpha = 1f - amount / handoff)
            }
        }
    }.layout { measurable, constraints ->
        val body = measurable.measure(constraints.copy(minHeight = 0, maxHeight = Constraints.Infinity))
        val lines = if (amount < 1f) preview(body.width) else null
        // First and last lines have different font padding at some densities.
        // Reserve both endpoints but only draw the chosen two lines.
        val head = if (lines != null && lines.lineCount > 2) lines.getLineBottom(1).roundToInt()
            else lines?.size?.height ?: body.height
        val tail = if (lines != null && lines.lineCount > 2)
            lines.size.height - lines.getLineTop(lines.lineCount - 2).roundToInt() else head
        val folded = maxOf(head, tail)
        val height = constraints.constrainHeight(lerp(folded, body.height, amount))
        sample = lines?.takeIf { amount > 0f && amount < handoff }
        compactTop = if (followTail) (folded - tail).toFloat() else 0f
        compactHeight = (if (followTail) folded else head).toFloat()
        origin = if (followTail && lines != null) (folded - lines.size.height).toFloat() else 0f
        layout(body.width, height) {
            val offset = if (followTail) (height - body.height).coerceAtMost(0) else 0
            if (amount == 0f || amount >= .4f) body.placeRelative(0, offset)
            else body.placeRelativeWithLayer(0, offset) {
                alpha = ((amount - handoff) / (.4f - handoff)).coerceIn(0f, 1f)
            }
        }
    }
}
