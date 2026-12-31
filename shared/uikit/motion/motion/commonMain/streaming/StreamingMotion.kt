package ru.aequicor.uikit.motion

import androidx.compose.animation.core.*
import androidx.compose.foundation.ScrollState
import androidx.compose.foundation.layout.Box
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.*
import androidx.compose.ui.layout.layout
import androidx.compose.ui.unit.dp
import kotlin.math.roundToInt
import kotlin.math.sqrt
import kotlin.time.Duration.Companion.seconds
import kotlinx.coroutines.delay
import ru.aequicor.uikit.theme.Aurora
import ru.aequicor.uikit.tokens.toMillisInt

// Convert the measured mass/spring/damping triples to unit-mass Compose springs.
private val LayoutSpring = spring<Float>(stiffness = 360f / .6f, dampingRatio = 32f / (2f * sqrt(360f * .6f)))
private val ArrowSpring = spring<Float>(stiffness = 460f / .55f, dampingRatio = 30f / (2f * sqrt(460f * .55f)))
private val Ease = CubicBezierEasing(.16f, 1f, .30f, 1f)

@Composable
internal fun streamReduced() = Aurora.motion.normal.inWholeMilliseconds == 0L

internal data class StreamDisclosure(val amount: Float, val angle: Float)

@Composable
internal fun streamDisclosure(open: Boolean): StreamDisclosure {
    val inspected = LocalMotionFrame.current?.takeIf { it.scenario == "streaming-text" }
    if (inspected != null) return StreamDisclosure(inspected.properties["alpha"] ?: inspected.progress,
        (inspected.properties["reveal"] ?: inspected.progress) * 180f)
    val target = if (open) 1f else 0f
    val duration = if (open) Aurora.motion.normal.toMillisInt() * 11 / 12 else Aurora.motion.fast.toMillisInt()
    val reveal by animateFloatAsState(target, tween(duration, easing = Ease), label = "stream disclosure")
    val angle by animateFloatAsState(target * 180f, ArrowSpring, label = "stream arrow")
    return if (streamReduced()) StreamDisclosure(target, target * 180f) else StreamDisclosure(reveal, angle)
}

@Composable
internal fun StreamReveal(amount: Float, content: @Composable () -> Unit) {
    if (amount <= 0f) return
    Box(Modifier.clipToBounds().layout { measurable, constraints ->
        val body = measurable.measure(constraints.copy(minHeight = 0))
        layout(body.width, (body.height * amount).roundToInt()) {
            body.placeWithLayer(0, 0) {
                alpha = amount
                translationY = -4.dp.toPx() * (1f - amount)
            }
        }
    }) { content() }
}

/** Never issue scroll commands while receiving text. Only the measured content moves.
 * Once finished, the same viewport belongs to the reader. */
@Composable
internal fun Modifier.streamContentMotion(scroll: ScrollState, working: Boolean): Modifier {
    val reduced = streamReduced()
    val end = if (working && scroll.maxValue != Int.MAX_VALUE) scroll.maxValue.toFloat() else 0f
    val drift = animateFloatAsState(end, if (reduced) snap() else LayoutSpring, label = "stream follow")
    return graphicsLayer {
        translationY = if (working) -(if (reduced) end else drift.value).coerceIn(0f, end) else 0f
    }
}

@Composable
internal fun Modifier.streamEdges(capped: Boolean, working: Boolean): Modifier {
    if (!capped) return this
    val fade = Aurora.spacing.medium
    return graphicsLayer { compositingStrategy = CompositingStrategy.Offscreen }.drawWithContent {
        drawContent()
        val edge = minOf(fade.toPx(), size.height / 2)
        if (edge > 0f) {
            val strip = Size(size.width, edge)
            drawRect(Brush.verticalGradient(listOf(Color.Transparent, Color.Black), endY = edge),
                size = strip, blendMode = BlendMode.DstIn)
            if (!working) drawRect(Brush.verticalGradient(listOf(Color.Black, Color.Transparent),
                startY = size.height - edge, endY = size.height),
                Offset(0f, size.height - edge), strip, blendMode = BlendMode.DstIn)
        }
    }
}

/** One entrance per additional row. Changing its text keeps the same animation instance. */
@Composable
internal fun Modifier.streamRow(enter: Boolean): Modifier {
    if (!enter || streamReduced()) return this
    val opacity = remember { Animatable(0f) }
    val y = remember { Animatable(1f) }
    val duration = Aurora.motion.normal.toMillisInt() * 3 / 4
    LaunchedEffect(duration) { opacity.animateTo(1f, tween(duration, easing = Ease)) }
    LaunchedEffect(Unit) { y.animateTo(0f, LayoutSpring) }
    return graphicsLayer { alpha = opacity.value; translationY = 6.dp.toPx() * y.value }
}

@Composable
internal fun Modifier.streamShimmer(base: Color, highlight: Color): Modifier {
    if (streamReduced() || LocalMotionFrame.current != null) return this
    val transition = rememberInfiniteTransition(label = "stream status")
    val position = transition.animateFloat(0f, 1f, infiniteRepeatable(
        tween((Aurora.motion.normal.toMillisInt() * 7.5f).roundToInt().coerceAtLeast(1), easing = LinearEasing)
    ), label = "stream shimmer")
    return graphicsLayer { compositingStrategy = CompositingStrategy.Offscreen }.drawWithContent {
        drawContent()
        val x = (position.value * 3 - 1) * size.width
        val span = size.width * .42f
        if (span > 0f) drawRect(
            Brush.linearGradient(listOf(base, highlight, base),
                Offset(x - span, 0f), Offset(x + span, span * .73f)),
            blendMode = BlendMode.SrcIn,
        )
    }
}

/** Smooth bursts without making the host await animation, retyping restored history or chopping
 * a surrogate pair in two. Updates that change the prefix replace it immediately. */
@Composable
internal fun streamedPrefix(value: String, streaming: Boolean): String {
    if (!streaming || streamReduced()) return value
    var shown by remember { mutableStateOf(value) }
    val target by rememberUpdatedState(value)
    val window = Aurora.motion.fast.toMillisInt().coerceAtLeast(1)
    LaunchedEffect(window) {
        snapshotFlow { target }.collect { latest ->
            if (!latest.startsWith(shown)) {
                shown = latest
                return@collect
            }
            if (shown == latest) return@collect
            var previous = withFrameNanos { it }
            while (shown != target) {
                val frame = withFrameNanos { it }
                val source = target
                val elapsed = (frame - previous) / 1_000_000f
                previous = frame
                val pending = source.length - shown.length
                if (pending <= 0 || !source.startsWith(shown)) { shown = source; break }
                val advance = maxOf(1, (elapsed * maxOf(.09f, pending * 3f / window)).roundToInt())
                val end = shown.length + advance.coerceAtMost(pending)
                shown = source.take(source.streamBoundary(end))
            }
        }
    }
    if (!value.startsWith(shown)) return value
    return shown
}

private const val ReplayRate = 90
internal fun replayDuration(value: String) = (value.length.toDouble() / ReplayRate).seconds

/** Only the demo generates sample revisions. Production always renders the host's text. */
internal suspend fun replayStream(value: String, onChange: (String) -> Unit) {
    val started = withFrameNanos { it }
    var last = 0
    while (last < value.length) {
        val elapsed = withFrameNanos { it } - started
        val requested = (elapsed / 1_000_000_000.0 * ReplayRate).toInt().coerceAtMost(value.length)
        if (requested <= last) continue
        last = value.streamBoundary(requested)
        onChange(value.take(last))
    }
    delay(500)
}

/** Keep common composed characters intact when Motion slices a received chunk.
 * Only inspect the cut and adjacent continuations. Never wait for a future packet. */
internal fun String.streamBoundary(requested: Int): Int {
    var end = requested
    while (end in 1 until length) {
        val current = this[end]
        val previous = this[end - 1]
        when {
            previous.isHighSurrogate() && current.isLowSurrogate() -> end++
            previous == '\r' && current == '\n' -> end++
            current == '\u200D' || previous == '\u200D' -> end++
            current == '\uD83C' && end + 1 < length && this[end + 1] in '\uDFFB'..'\uDFFF' -> end += 2
            current.category == CharCategory.NON_SPACING_MARK ||
                current.category == CharCategory.COMBINING_SPACING_MARK ||
                current.category == CharCategory.ENCLOSING_MARK -> end++
            else -> break
        }
    }
    return end
}
