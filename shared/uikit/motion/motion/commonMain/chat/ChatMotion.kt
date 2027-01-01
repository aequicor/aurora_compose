package ru.aequicor.uikit.motion

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.animateIntAsState
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.graphics.*
import androidx.compose.ui.layout.layout
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.util.lerp
import kotlin.math.roundToInt
import kotlinx.coroutines.delay
import ru.aequicor.uikit.theme.Aurora
import ru.aequicor.uikit.tokens.toMillisInt

/** Keep frame reads in measure and draw. A moving clip should not recompose
 * the complete Markdown answer, selection containers and event subtree. */
@Stable
internal class ChatDisclosureMotion(
    private val reveal: State<Float>,
    val scale: Float,
    private val ink: State<Float>,
    private val angle: State<Float>,
) {
    val progress get() = reveal.value
    val opacity get() = ink.value
    val arrowAngle get() = angle.value

    companion object {
        val Closed = fixed(0f)
        val Open = fixed(1f)
        fun fixed(progress: Float, scale: Float = 1f, opacity: Float = progress, angle: Float = -90f * (1f - progress)) =
            ChatDisclosureMotion(mutableFloatStateOf(progress), scale, mutableFloatStateOf(opacity), mutableFloatStateOf(angle))
    }
}

// The ordinary 220 ms transition in AI Studio relative to Aurora's 240 ms profile.
@Composable
internal fun workDuration() = Aurora.motion.normal.toMillisInt() * 11 / 12

@ru.aequicor.uikit.tokens.AuroraInternalApi
const val AnswerHandoffScenario = "answer-handoff"

@ru.aequicor.uikit.tokens.AuroraInternalApi
const val LongAnswerHandoffScenario = "long-answer-handoff"

// Keep the text aligned with the last result as the timeline folds above it.
internal fun Modifier.answerHandoff(motion: ChatDisclosureMotion, inset: Dp, gap: Dp) =
    layout { measurable, constraints ->
        val remaining = motion.progress
        val start = (inset.toPx() * remaining).roundToInt()
        val width = start.coerceAtMost(constraints.maxWidth)
        val answer = measurable.measure(constraints.copy(
            minWidth = (constraints.minWidth - width).coerceAtLeast(0),
            maxWidth = constraints.maxWidth - width,
        ))
        // The history already included its bottom padding before the transfer.
        val overlap = (gap.toPx() * remaining).roundToInt().coerceAtMost(answer.height - constraints.minHeight)
        layout(answer.width + width, answer.height - overlap) { answer.placeRelative(start, -overlap) }
    }

@Composable
internal fun chatDisclosure(
    expanded: Boolean, interactions: MutableInteractionSource, finishing: Boolean = false,
): ChatDisclosureMotion {
    if (LocalMotionFrame.current?.scenario == "chat-tool") return ChatDisclosureMotion.Open
    LocalMotionFrame.current?.takeIf {
        it.scenario == AnswerHandoffScenario || it.scenario == LongAnswerHandoffScenario ||
            it.scenario == "chat-history" || (it.scenario == "cascade" && "arrow" in it.properties)
    }?.let {
        val progress = it.properties["reveal"] ?: it.progress
        val arrow = it.properties["arrow"] ?: progress
        return ChatDisclosureMotion.fixed(progress, it.properties["scale"] ?: 1f,
            it.properties["alpha"] ?: it.progress, -90f * (1f - arrow))
    }
    val pressed by interactions.collectIsPressedAsState()
    val scale = Press.Surface.scale(pressed)
    val duration = if (finishing) handoffDuration() else workDuration()
    val target = if (expanded) 1f else 0f
    if (duration == 0) return if (expanded) ChatDisclosureMotion.Open else ChatDisclosureMotion.Closed
    val reveal = remember { Animatable(target) }
    val opacity = remember { mutableFloatStateOf(target) }
    var ink by opacity
    LaunchedEffect(expanded, duration) {
        val start = reveal.value
        val startInk = if (start == 0f && expanded) 1f else ink
        if (start != target) {
            val easing = if (finishing) stageHandoff else FastOutSlowInEasing
            reveal.animateTo(target, tween(duration, easing = easing)) {
                // A single clock drives the clip, width and ink. Reversing during
                // a fade preserves the ink that was actually on the screen.
                val fraction = ((value - start) / (target - start)).coerceIn(0f, 1f)
                ink = if (finishing) kotlin.math.sqrt(value.coerceAtLeast(0f))
                else startInk + (target - startInk) * fraction
            }
        }
        ink = target
    }
    val angle = workArrow(expanded)
    observeMotion("chat-history") {
        mapOf("alpha" to ink, "reveal" to reveal.value, "scale" to scale, "arrow" to 1f + angle.value / 90f)
    }
    return remember(reveal, scale, angle) { ChatDisclosureMotion(reveal.asState(), scale, opacity, angle) }
}

/** The final text can arrive on the same frame as the last work event.
 * Retain the last measured outer size rather than summing two full bodies. */
internal class ReplyHandoff {
    private var width = 0
    private var height = 0
    private var hadText = false
    var timelineWidth = 0
        private set
    fun capture(width: Int, height: Int, timelineWidth: Int, hadText: Boolean) {
        this.width = width
        this.height = height
        this.hadText = hadText
        this.timelineWidth = timelineWidth
    }
    fun width(final: Int, progress: Float) = if (width > 0) lerp(final, width, progress) else final
    fun height(final: Int, progress: Float) = if (height > 0) lerp(final, height, progress) else final
    fun opacity(progress: Float) = if (hadText) 1f else 1f - progress
}

/** The header moves the rows above the answer. Integer animation retains the
 * last placed pixel on reversal, independently of the height of the timeline. */
@Composable
internal fun historyClearance(open: Boolean, height: Int, motion: ChatDisclosureMotion): State<Int> {
    val duration = workDuration()
    if (LocalMotionFrame.current != null) return rememberUpdatedState((motion.progress * height).roundToInt())
    val target = if (open) height else 0
    return if (duration == 0) rememberUpdatedState(target) else
        animateIntAsState(target, tween(duration), label = "work header clearance")
}

@Composable
internal fun workHeaderSpace(available: Boolean): State<Float>? {
    val duration = workDuration()
    if (duration == 0) return if (available) rememberUpdatedState(1f) else null
    val height = animateFloatAsState(if (available) 1f else 0f, tween(duration), label = "work header space")
    val drawn by remember(height) { derivedStateOf { height.value > 0f } }
    return height.takeIf { available || drawn }
}

@Composable
internal fun ChatHistoryReveal(motion: ChatDisclosureMotion, content: @Composable () -> Unit) {
    Box(Modifier.clipToBounds().layout { measurable, constraints ->
        // The content retains the expanded width. Only its viewport changes on reversal.
        val placeable = measurable.measure(constraints)
        layout(placeable.width, (placeable.height * motion.progress).roundToInt()) {
            placeable.placeRelativeWithLayer(0, 0) { alpha = motion.opacity }
        }
    }) { content() }
}

/** Read the opacity in the drawing layer, keeping the message out of the
 * composition path on every frame of a badge entrance or exit. */
@Stable
internal class MessageReveal(val interactive: Boolean, private val level: () -> Float) {
    val opacity get() = level()
    val drawn by derivedStateOf { opacity > 0f }
    constructor(interactive: Boolean, value: Float) : this(interactive, { value })
    companion object {
        val Hidden = MessageReveal(false, 0f)
        val Visible = MessageReveal(true, 1f)
    }
}

private const val MessageHoverMillis = 500L

@Composable
private fun revealMessageControl(visible: Boolean, immediate: Boolean, label: String): MessageReveal {
    val duration = workDuration()
    val opacity = animateFloatAsState(
        if (visible) 1f else 0f,
        tween(if (immediate) 0 else duration, easing = FastOutSlowInEasing),
        label = label,
    )
    val scenario = LocalMotionFrame.current?.scenario
    if (scenario == "chat-history" || scenario == "chat-menu" || scenario == "chat-tool") return MessageReveal.Visible
    if (immediate || duration == 0) return if (visible) MessageReveal.Visible else MessageReveal.Hidden
    return remember(visible, opacity) { MessageReveal(visible) { opacity.value } }
}

@Composable
internal fun messageBadge(connected: Boolean, overBubble: Boolean, pinned: Boolean, menu: Boolean, incoming: Boolean): MessageReveal {
    var admitted by remember { mutableStateOf(false) }
    val fade = workDuration()
    LaunchedEffect(connected, overBubble, menu, fade) {
        when {
            menu -> Unit
            !connected -> { if (admitted) delay(fade.toLong()); admitted = false }
            overBubble && !admitted -> { delay(MessageHoverMillis); admitted = true }
        }
    }
    val visible = pinned || connected && admitted
    val opacity = remember { Animatable(if (visible) 1f else 0f) }
    val drawn by remember { derivedStateOf { opacity.value > 0f } }
    if (visible || drawn) LaunchedEffect(visible, pinned, fade) {
        val target = if (visible) 1f else 0f
        // An interrupted fade starts at the displayed opacity and uses the same
        // easing and duration as an uninterrupted hover, including on re-entry.
        if (pinned || fade == 0) opacity.snapTo(target)
        else opacity.animateTo(target, tween(fade, easing = FastOutSlowInEasing))
    }
    val frame = LocalMotionFrame.current
    if (incoming) {
        if (frame?.scenario == "chat-history" || frame?.scenario == "chat-menu") return MessageReveal.Visible
        if (frame?.scenario == "chat-badge") return MessageReveal(false, frame.properties["alpha"] ?: frame.progress)
        observeMotion("chat-badge") { mapOf("alpha" to opacity.value) }
    }
    return remember(menu, visible, opacity) { MessageReveal(menu || visible) { opacity.value } }
}

@Composable
internal fun workAccess(
    hovered: Boolean, menu: Boolean, pinned: Boolean, selecting: Boolean,
): MessageReveal {
    var admitted by remember { mutableStateOf(false) }
    var fading by remember { mutableStateOf(false) }
    val fade = workDuration()
    LaunchedEffect(hovered, pinned, menu, selecting, fade) {
        when {
            pinned || hovered -> {
                // Reversing an exit is the continuation of the same hover.
                if (!pinned && !admitted && !fading) delay(MessageHoverMillis)
                fading = false
                admitted = true
            }
            !menu && !selecting -> {
                if (admitted) delay(MessageHoverMillis)
                fading = admitted
                admitted = false
                if (fading) delay(fade.toLong())
                fading = false
            }
        }
    }
    return revealMessageControl(admitted || pinned, pinned, "work header")
}

/** Capture the measured sending footer, including its localized caption. The
 * time stays anchored to the moving surface rather than sliding with the text. */
internal class DeliveryMotion(private val progress: State<Float>) {
    private val fraction get() = if (height == 0) 1f else progress.value
    private var width = 0
    private var height = 0
    private var stampTop = 0

    fun sentFrom(width: Int, height: Int, stampTop: Int) {
        this.width = width
        this.height = height
        this.stampTop = stampTop
    }

    fun width(target: Int) = lerp(width, target, fraction)
    fun height(target: Int) = lerp(height, target, fraction)
    fun stampTop(target: Int) = lerp(stampTop, target, fraction)
}

@Composable
internal fun rememberDeliveryMotion(sending: Boolean): DeliveryMotion? {
    val duration = Aurora.motion.normal.toMillisInt()
    if (duration == 0 || LocalMotionFrame.current != null) return null
    val progress = animateFloatAsState(
        if (sending) 0f else 1f, tween(if (sending) 0 else duration), label = "ChatDelivery",
    )
    return remember { DeliveryMotion(progress) }
}

/** Resize inside the painted surface. A critically damped spring can follow new
 * measurements mid-flight without restarting a fixed-duration entrance. */
@Composable
internal fun Modifier.replyGrowth(active: Boolean): Modifier {
    val duration = Aurora.motion.fast.toMillisInt()
    if (!active || duration == 0 || LocalMotionFrame.current != null) return this
    val rate = 6000f / duration
    return animateContentSize(spring(dampingRatio = 1f, stiffness = rate * rate))
}

/** One sweep per reply, outside the lazy slots. A change from a single bubble
 * to multiple rows during the sweep must not dispose its clock or restart it. */
@Composable
internal fun Modifier.replyArrival(id: String?, list: LazyListState, firstRow: Int): Modifier {
    val duration = Aurora.motion.normal.toMillisInt() * 4
    if (id == null || duration == 0 || LocalMotionFrame.current?.scenario == StageHandoffScenario) return this
    val fraction = remember(id) { Animatable(0f) }
    LaunchedEffect(fraction, duration) {
        fraction.animateTo(1f, tween(duration, easing = LinearEasing))
    }
    val done by remember(fraction) { derivedStateOf { fraction.value >= 1f } }
    if (done) return this
    return graphicsLayer { compositingStrategy = CompositingStrategy.Offscreen }.drawWithContent {
        drawContent()
        // Offsets are relative to the bottom padding in the reversed list.
        val layout = list.layoutInfo
        val visible = layout.visibleItemsInfo
        val first = visible.lastOrNull { it.index <= firstRow } ?: return@drawWithContent
        val last = visible.first()
        val top = (layout.viewportEndOffset - first.offset - first.size).coerceAtLeast(0).toFloat()
        val bottom = minOf(size.height, (layout.viewportEndOffset - last.offset).toFloat())
        val band = (bottom - top) * .25f
        val front = top + (bottom - top + band) * fraction.value
        if (band > 0f) clipRect(top = top, bottom = bottom) {
            drawRect(
                Brush.verticalGradient(listOf(Color.Black, Color.Transparent), startY = front - band, endY = front),
                blendMode = BlendMode.DstIn,
            )
        }
    }
}

/** Give the pointer one short crossing interval between the badge and its separate popup window. */
@Composable
internal fun retainMenuHover(hoverOpened: Boolean, inside: Boolean, visited: Boolean, dismiss: () -> Unit) {
    val close by rememberUpdatedState(dismiss)
    LaunchedEffect(hoverOpened, inside, visited) {
        if (hoverOpened && !inside) {
            if (!visited) delay(120)
            close()
        }
    }
}

/** A detached button over the history. Showing it does not change the scroll range. */
@Composable
internal fun ChatTailVisibility(visible: Boolean, modifier: Modifier, content: @Composable () -> Unit) {
    val millis = Aurora.motion.fast.toMillisInt()
    AnimatedVisibility(visible, modifier, enter = fadeIn(tween(millis)), exit = fadeOut(tween(millis))) {
        content()
    }
}
