package ru.aequicor.uikit.motion

import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Paint
import androidx.compose.ui.text.TextLayoutResult
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.isActive
import ru.aequicor.uikit.theme.Aurora
import ru.aequicor.uikit.tokens.toMillisInt

private const val AnimatedTail = 80

/** Work in offsets of the formatted, displayed string. Appending punctuation
 * or the rest of a split word continues its fade instead of blinking it twice. */
internal class WordReveal(initial: String, private val duration: Int) {
    data class Word(val start: Int, val end: Int, val at: Long)
    private val stagger = duration / 4L
    val maxDelay = (duration * 90L / 112L).coerceAtLeast(1L)
    private var previous = initial
    private var now by mutableLongStateOf(0L)
    var words by mutableStateOf(emptyList<Word>())
        private set
    val pending get() = words.isNotEmpty()

    fun submit(value: String) {
        val old = previous
        if (old == value) return
        previous = value
        if (!value.startsWith(old)) {
            words = emptyList()
            return
        }
        val tail = (value.length - AnimatedTail).coerceAtLeast(0)
        val shown = words.filterTo(mutableListOf()) { it.start >= tail }
        var start = maxOf(tail, old.length)
        if (start > 0 && !value[start - 1].isWhitespace() && !value[start].isWhitespace()) {
            while (start < value.length && !value[start].isWhitespace()) start++
            val last = shown.lastOrNull()
            if (last != null && last.end == old.length) shown[shown.lastIndex] = last.copy(end = start)
        }
        val limit = now + maxDelay
        val begin = (shown.lastOrNull()?.at?.plus(stagger) ?: now).coerceIn(now, limit)
        shown += schedule(value, start, begin, limit)
        words = shown
    }

    fun initialWords(value: String) = schedule(value, 0, 0L, maxDelay)

    private fun schedule(value: String, from: Int, begin: Long, limit: Long): List<Word> {
        var start = from
        val fresh = mutableListOf<IntRange>()
        while (start < value.length) {
            if (value[start].isWhitespace()) { start++; continue }
            val first = start
            while (start < value.length && !value[start].isWhitespace()) start++
            fresh += first until start
        }
        val step = minOf(stagger, (limit - begin) / (fresh.size - 1).coerceAtLeast(1))
        return fresh.mapIndexed { i, r -> Word(r.first, r.last + 1, begin + i * step) }
    }

    fun advance(millis: Long) {
        now += millis
        if (words.any { now - it.at >= duration }) words = words.filter { now - it.at < duration }
    }

    fun opacity(word: Word, elapsed: Long = now) = ((elapsed - word.at).toFloat() / duration).coerceIn(0f, 1f)
}

@Composable
internal fun wordRevealDuration() = Aurora.motion.fast.toMillisInt() * 4 / 5

/** Lay the current revision out once. Only paint changes on the following
 * frames, so neither line wrapping nor the selection moves as words appear. */
@Composable
internal fun Modifier.revealResponseWords(
    text: String, streaming: Boolean, layout: () -> TextLayoutResult?,
): Modifier {
    if (!streaming || streamReduced()) return this
    val millis = wordRevealDuration()
    if (millis == 0) return this
    val reveal = remember(millis) { WordReveal(text, millis) }
    SideEffect { reveal.submit(text) }
    LaunchedEffect(reveal) {
        // A collecting Boolean flow can miss a false → true change when the
        // last word finishes and the next packet arrives in one snapshot.
        while (isActive) {
            snapshotFlow { reveal.pending }.first { it }
            var last = withFrameNanos { it }
            while (reveal.pending) {
                val next = withFrameNanos { it }
                val elapsed = (next - last) / 1_000_000L
                reveal.advance(elapsed)
                last += elapsed * 1_000_000L
            }
        }
    }
    return wordMasks(layout, { data ->
        if (data.layoutInput.text.text == text) reveal.words else emptyList()
    }) { reveal.opacity(it) }
}

/** Use the measured line ends, including soft wraps. Only the visible prefix
 * needs a schedule, even if the underlying Markdown document is very long. */
internal fun Modifier.revealFirstLines(
    layout: () -> TextLayoutResult?, reveal: WordReveal, elapsed: () -> Long,
): Modifier {
    return wordMasks(layout, { data ->
        val end = data.getLineEnd(minOf(1, data.lineCount - 1), visibleEnd = true)
        reveal.initialWords(data.layoutInput.text.text.take(end))
    }) { reveal.opacity(it, elapsed()) }
}

private fun Modifier.wordMasks(
    layout: () -> TextLayoutResult?,
    words: (TextLayoutResult) -> List<WordReveal.Word>,
    opacity: (WordReveal.Word) -> Float,
): Modifier = drawWithCache {
    val data = layout()
    val paths = if (data == null) emptyList() else words(data).mapNotNull { word ->
        if (word.end > data.layoutInput.text.length) null else word to data.getPathForRange(word.start, word.end)
    }
    if (paths.isEmpty()) return@drawWithCache onDrawWithContent { drawContent() }
    val bounds = Rect(Offset.Zero, size)
    val paint = Paint()
    onDrawWithContent {
        val canvas = drawContext.canvas
        canvas.saveLayer(bounds, paint)
        drawContent()
        for ((word, path) in paths) {
            drawPath(path, Color.Black, alpha = 1f - opacity(word), blendMode = BlendMode.DstOut)
        }
        canvas.restore()
    }
}
