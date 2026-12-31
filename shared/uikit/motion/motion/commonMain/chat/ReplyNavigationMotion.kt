package ru.aequicor.uikit.motion

import ru.aequicor.uikit.tokens.AuroraInternalApi
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animate
import androidx.compose.foundation.gestures.scrollBy
import androidx.compose.foundation.lazy.LazyLayoutScrollScope
import androidx.compose.foundation.lazy.LazyListLayoutInfo
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.layout.LazyLayoutScrollScope as LazyScrollScope
import androidx.compose.ui.MotionDurationScale
import kotlin.math.abs
import kotlin.time.Duration
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.delay
import ru.aequicor.uikit.tokens.AuroraMotion
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.interaction.InteractionSource
import androidx.compose.foundation.interaction.collectIsHoveredAsState
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.graphics.Color
import ru.aequicor.uikit.theme.Aurora
import ru.aequicor.uikit.tokens.toMillisInt

@AuroraInternalApi
const val ReplyJumpScenario = "reply-jump"
private const val MaxTravelFrame = 32_000_000L

/** The left stripe remains unchanged when the text and the quote glyph react. */
@Composable
internal fun Modifier.sentReplyIndication(input: InteractionSource, focused: Boolean): Modifier {
    val hover by input.collectIsHoveredAsState()
    val pressed by input.collectIsPressedAsState()
    val motion = Aurora.motion
    val mask = if (Aurora.colors.isDark) Color.White else Color.Black
    val target = when {
        pressed -> .30f
        focused -> .16f
        hover -> .10f
        else -> 0f
    }
    val opacity = animateFloatAsState(
        target, tween(motion.fast.toMillisInt() / 2, easing = motion.standardEasing), label = "Sent reply",
    )
    return drawWithContent {
        drawContent()
        if (opacity.value > 0f) drawRect(mask, alpha = opacity.value)
    }
}

/** The row is not necessarily composed yet. Until it is measured, use the lazy
 * layout's distance estimate. Afterwards follow the actual text or tool region,
 * including any height changes while a folded step opens. */
internal suspend fun LazyListState.revealReference(
    motion: AuroraMotion,
    index: () -> Int?,
    measuredDistance: () -> Float?,
) {
    val initial = index() ?: return
    val scale = currentCoroutineContext()[MotionDurationScale]?.scaleFactor ?: 1f
    val reduced = motion.normal == Duration.ZERO || motion.slow == Duration.ZERO || scale <= 0f
    if (reduced) {
        if (initial in 0 until layoutInfo.totalItemsCount && layoutInfo.visibleItemsInfo.none { it.index == initial }) {
            scrollToItem(initial)
        }
        withFrameNanos { }
        measuredDistance()?.let { if (abs(it) > .5f) scrollBy(it) }
        return
    }

    // A single scroll mutation gives a touch drag or wheel input priority over the
    // whole trip. Never jump past a group of rows just to make the target visible.
    scroll {
        val lazy = LazyLayoutScrollScope(this@revealReference, this)
        val duration = (motion.slow.inWholeNanoseconds * scale.toDouble()).toLong().coerceAtLeast(1)
        var lastTime = withFrameNanos { it }
        var elapsed = 0L
        var previous = 0f
        while (elapsed < duration && previous < 1f) {
            val time = withFrameNanos { it }
            val row = index() ?: break
            if (row !in 0 until lazy.itemCount) break
            // Composing a previously unseen Markdown row can stall the first
            // trip. Never spend the entire remaining distance in one catch-up frame.
            elapsed = (elapsed + (time - lastTime).coerceIn(0L, MaxTravelFrame)).coerceAtMost(duration)
            lastTime = time
            val progress = FastOutSlowInEasing.transform(elapsed.toFloat() / duration)
            val remaining = measuredDistance() ?: lazy.estimatedDistance(row, layoutInfo)
            val fraction = ((progress - previous) / (1f - previous)).coerceIn(0f, 1f)
            previous = progress
            if (abs(remaining) > .5f) scrollBy(remaining * fraction)
        }
    }
}

private fun LazyScrollScope.estimatedDistance(
    index: Int, layout: LazyListLayoutInfo,
): Float {
    if (index in firstVisibleItemIndex..lastVisibleItemIndex) return 0f
    val visible = layout.visibleItemsInfo
    if (visible.isEmpty()) return 0f
    val area = layout.viewportSize.height - layout.beforeContentPadding - layout.afterContentPadding
    val average = visible.sumOf { it.size }.toFloat() / visible.size
    val centre = ((area - average) / 2f).coerceAtLeast(0f)
    return calculateDistanceTo(index) - centre
}

/** Owned by the request, not by a recyclable LazyColumn item. */
internal class ReferenceGlow {
    var alpha by mutableFloatStateOf(1f)
        private set

    suspend fun show(motion: AuroraMotion) {
        delay(1_200)
        val duration = motion.normal.toMillisInt() * 5 / 4
        if (duration > 0) {
            animate(1f, 0f, animationSpec = tween(duration, easing = FastOutSlowInEasing)) { amount, _ ->
                alpha = amount
            }
        }
    }
}
