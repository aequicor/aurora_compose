package ru.aequicor.uikit.chat

import androidx.compose.foundation.ScrollState
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathOperation
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.input.key.*
import androidx.compose.ui.input.pointer.*
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.style.ResolvedTextDirection
import ru.aequicor.uikit.primitives.markdown.*
import kotlin.math.ceil
import kotlin.math.roundToInt

/** The two sides of a card are real, consecutive UTF-16 offsets in the same field. */
internal fun String.quoteAt(offset: Int): Int? = when {
    getOrNull(offset) == QuoteMarker -> offset
    getOrNull(offset - 1) == QuoteMarker -> offset - 1
    else -> null
}

internal fun String.anotherQuoteAfter(quote: Int): Boolean {
    val next = quote + 1
    return getOrNull(next + breakAt(next)) == QuoteMarker
}

/** Text coordinates are relative to the scrolling document, including during a drag. */
internal class QuoteLayout(
    val document: MarkdownDocument,
    private val projection: MarkdownProjection,
    private val layout: TextLayoutResult,
    val left: Int,
    val right: Int,
    private val gap: Int,
    private val caretHeight: Int,
) {
    val source: String get() = document.source
    private fun lineAt(offset: Int) = layout.getLineForOffset(projection.originalToTransformed(offset))
    private val quotes = document.blocks.filter { it.kind == BlockKind.Reference }.associate {
        lineAt(it.range.min) to it.range.min
    }

    /**
     * Foundation paints text selections with getPathForRange. Split the range
     * around object placeholders, retaining the actual glyph and bidirectional
     * bounds. A selected line break gets one visible space, like an editor ¶.
     */
    fun selectionPath(range: TextRange): Path {
        val glyphs = Path()
        val objects = Path()
        val end = range.max.coerceAtMost(source.length)
        var from = range.min
        fun text(until: Int) {
            if (until <= from) return
            val start = projection.originalToTransformed(from)
            val stop = projection.originalToTransformed(until)
            if (start < stop) glyphs.addPath(layout.getPathForRange(start, stop))
        }
        val space = left.toFloat().coerceAtLeast(1f)
        for ((line, offset) in quotes) {
            val before = offset - source.breakBefore(offset)
            val after = offset + 1
            val next = after + source.breakAt(after)
            if (next <= from) continue
            if (before >= end) break
            text(minOf(before, end))
            if (from < offset && end > before && before < offset && line > 0 &&
                source.getOrNull(before - 1) != QuoteMarker) {
                val last = layout.getCursorRect(projection.originalToTransformed(before))
                val x = last.left.coerceIn(0f, (layout.size.width - space).coerceAtLeast(0f))
                objects.addRect(Rect(x, last.top, x + space, last.bottom))
            }
            val selected = offset in from until end
            val breaks = next > after && end > after && from < next
            if (selected || breaks) {
                val y = layout.getLineTop(line).roundToInt().toFloat()
                val b = layout.getLineBottom(line).roundToInt().toFloat()
                // A gap between two quotes belongs to their separator only.
                val bottom = when {
                    !breaks && source.anotherQuoteAfter(offset) -> b - gap
                    breaks && end > next && source.getOrNull(next) != QuoteMarker -> {
                        val textTop = layout.getCursorRect(projection.originalToTransformed(next)).top
                        maxOf(b, ceil(textTop))
                    }
                    else -> b
                }
                val edge = (right + left).toFloat()
                objects.addRect(Rect(if (selected) 0f else edge, y, if (breaks) edge + space else edge, bottom))
            }
            from = maxOf(from, next)
        }
        text(end)
        // Skia can wind a native selection in the opposite direction to addRect.
        // A union avoids cancellation at fractional paragraph boundaries on Web.
        return when {
            objects.isEmpty -> glyphs
            glyphs.isEmpty -> objects
            else -> Path.combine(PathOperation.Union, glyphs, objects)
        }
    }

    fun rightToLeft(offset: Int): Boolean {
        val position = projection.originalToTransformed(offset)
        val direction = if (layout.layoutInput.text.isEmpty() || source.quoteAt(offset) != null) {
            layout.getParagraphDirection(position)
        } else layout.getBidiRunDirection(position.coerceAtMost(layout.layoutInput.text.lastIndex))
        return direction == ResolvedTextDirection.Rtl
    }

    fun wordLimit(index: Int, forward: Boolean): Int? {
        val position = projection.originalToTransformed(index)
        if (position !in layout.layoutInput.text.indices) return null
        val word = layout.getWordBoundary(position)
        if (position !in word) return null
        return projection.transformedToOriginal(if (forward) word.max else word.min)
    }

    /** Visual (wrapped) lines are narrower than source paragraphs. Zero-width
     * anchors and hidden Markdown must not extend a range into the next row. */
    fun lineEdge(offset: Int, backward: Boolean, paragraph: TextRange, fromWrappedEnd: Boolean): Int {
        if (source.quoteAt(offset) != null) return if (backward) paragraph.min else paragraph.max
        val row = lineAt(offset)
        val line = if (fromWrappedEnd && row > 0) row - 1 else row
        val edge = if (backward) layout.getLineStart(line) else layout.getLineEnd(line, visibleEnd = true)
        val limit = if (backward) paragraph.min else paragraph.max
        if (projection.originalToTransformed(limit) == edge) return limit
        return projection.transformedToOriginal(edge).coerceIn(paragraph.min, paragraph.max)
    }

    // With a word wrapped mid-glyph-run one logical offset is both the end of
    // this row and the start of the next. Remember which side End selected.
    fun wrappedEnd(offset: Int): Rect? {
        if (source.quoteAt(offset) != null) return null
        val position = projection.originalToTransformed(offset)
        val line = layout.getLineForOffset(position)
        if (line == 0 || layout.getLineStart(line) != position ||
            layout.getLineEnd(line - 1, visibleEnd = true) != position) return null
        val x = if (rightToLeft(offset)) layout.getLineLeft(line - 1) else layout.getLineRight(line - 1)
        return Rect(x, layout.getLineTop(line - 1), x, layout.getLineBottom(line - 1))
    }

    fun cursor(offset: Int): Rect {
        val quote = source.quoteAt(offset) ?: return layout.getCursorRect(projection.originalToTransformed(offset))
        val bottom = layout.getLineBottom(lineAt(quote)) - if (source.anotherQuoteAfter(quote)) gap else 0
        val x = if (offset == quote) 0f else (right + left).toFloat()
        return Rect(x, bottom - caretHeight, x, bottom)
    }

    fun quoteAt(position: Offset): Int? = quotes[layout.getLineForVerticalPosition(position.y)]

    fun hasHiddenMarkup(offset: Int): Boolean = document.decorations.any { mark ->
        offset in mark.content.min..mark.content.max &&
            projection.originalToTransformed(mark.range.min) == projection.originalToTransformed(mark.content.min)
    }

    fun wordAt(position: Offset): TextRange? {
        quoteAt(position)?.let { return TextRange(it, it + 1) }
        return pointerWord(position, layout, projection)
    }

    fun actionAt(position: Offset, shortcut: Boolean): Decoration? =
        pointerAction(position, layout, projection, document, shortcut)

    fun hit(position: Offset): Int {
        if (position.y < 0) return 0
        if (position.y >= layout.size.height) return source.length
        val line = layout.getLineForVerticalPosition(position.y)
        quotes[line]?.let { return if (position.x < layout.size.width / 2f) it else it + 1 }
        val raw = projection.transformedToOriginal(layout.getOffsetForPosition(position))
        // Clicking beyond the end of a line can land after the zero-width newline
        // anchor, on the next paragraph. Prefer the stop on the actual clicked line.
        val quote = source.quoteAt(raw) ?: return raw
        return if (line < lineAt(quote)) quote - source.breakBefore(quote)
        else quote + 1 + source.breakAt(quote + 1)
    }

    /** Move by one editor viewport even when the transcript around it is much taller. */
    fun page(offset: Int, step: Int, column: Float, viewport: Int): Int {
        val current = cursor(offset)
        val targetY = current.center.y + step * viewport.coerceAtLeast(1)
        if (targetY <= 0f) return 0
        if (targetY >= layout.size.height) return source.length
        val target = hit(Offset(column, targetY))
        if (target != offset) return target
        // A very tall object can span the whole viewport.
        return vertical(offset, step, column)
    }

    fun vertical(offset: Int, step: Int, column: Float): Int {
        val current = source.quoteAt(offset)
        val line = lineAt(current ?: offset) + step
        if (line !in 0 until layout.lineCount) {
            return if (step < 0) 0 else source.length
        }
        val next = quotes[line]
        return when {
            next != null -> {
                // Enter from above on the left and from below on the right. Between
                // adjacent cards preserve the edge, independent of their heights.
                val after = if (current == null) step < 0 else offset > current
                if (after) next + 1 else next
            }
            current != null && step < 0 -> {
                val before = current - source.breakBefore(current)
                // An imported draft can omit the line separators. In that case the
                // boundary is shared by the object and the neighbouring text run.
                if (before == offset) projection.transformedToOriginal(layout.getLineStart(line)) else before
            }
            current != null -> {
                val after = current + 1 + source.breakAt(current + 1)
                if (after == offset) projection.transformedToOriginal(layout.getLineEnd(line)) else after
            }
            else -> hit(Offset(column, (layout.getLineTop(line) + layout.getLineBottom(line)) / 2f))
        }
    }
}

/** View-local navigation state. Content, selection and undo history belong to the host. */
internal class QuoteEditing(private val ui: ChatUi, private val scroll: ScrollState) {
    private val state get() = ui.state
    var layout by mutableStateOf<QuoteLayout?>(null)
    private var column: Float? = null
    private var pendingWord by mutableStateOf<Pair<String, Int>?>(null, referentialEqualityPolicy())

    // Revealing Markdown delimiters can wrap a word onto the next line.
    // Place the caret immediately, but keep the glyphs under the pointer
    // until the platform has decided whether this is a double click.
    private fun keepWordAtPointer(offset: Int, timeout: Long) {
        val pending = state.draft.text to offset
        pendingWord = pending
        ui.scope.launch {
            delay(timeout)
            if (pendingWord === pending) pendingWord = null
        }
    }

    fun showMarkup(text: String, selection: TextRange): Boolean {
        val pending = pendingWord ?: return true
        return !selection.collapsed || selection.end != pending.second || text != pending.first
    }

    private var wrappedEnd by mutableStateOf<Pair<String, Int>?>(null)

    fun edgeCaret(text: String, offset: Int): Rect? {
        val end = wrappedEnd ?: return null
        if (end.second != offset || end.first != text) return null
        return layout?.takeIf { it.source == text }?.wrappedEnd(offset)
    }
    private var pointer: Offset? = null

    fun highlight(selection: TextRange, color: Color) = Modifier.drawWithCache {
        val path = layout?.takeIf { it.source == state.draft.text }?.selectionPath(selection)
        onDrawBehind { if (path != null) drawPath(path, color) }
    }

    fun fieldEdit(next: TextRange, previous: TextRange): TextRange {
        column = null
        val p = pointer ?: return next
        val view = layout?.takeIf { it.source == state.draft.text } ?: return next
        if (view.source.quoteAt(next.end) == null) return next
        val hit = view.hit(p)
        return if (next.collapsed) TextRange(hit)
        else TextRange(if (previous.collapsed) previous.end else next.start, hit)
    }

    private fun select(range: TextRange) {
        state.editDraft(state.draft.copy(selection = range))
    }

    fun key(event: DraftKey, stops: SelectionStops): Boolean {
        pendingWord = null
        val draft = state.draft
        val measured = layout?.takeIf { it.source == draft.text }
        val onEnd = edgeCaret(draft.text, draft.selection.end) != null
        draft.moveOrDelete(event, stops, measured, onEnd)?.let {
            val toEnd = event.key == Key.MoveEnd || event.key == Key.NumPadMoveEnd ||
                event.isMetaPressed && (event.key == Key.DirectionRight || event.key == Key.NumPadDirectionRight)
            wrappedEnd = if (toEnd && measured?.wrappedEnd(it.selection.end) != null) it.text to it.selection.end else null
            column = null
            if (it != draft) state.editDraft(it)
            return true
        }
        if (event.isCtrlPressed || event.isMetaPressed || event.isAltPressed) return false
        if (event.key != Key.ShiftLeft && event.key != Key.ShiftRight) wrappedEnd = null
        val text = draft.text
        val selection = draft.selection
        val offset = selection.end
        val current = text.quoteAt(offset)
        val extend = event.isShiftPressed
        val step = when (event.key) {
            Key.DirectionUp, Key.PageUp, Key.NumPadDirectionUp, Key.DirectionLeft, Key.NumPadDirectionLeft, Key.Backspace -> -1
            else -> 1
        }
        val target = when (event.key) {
            Key.PageUp, Key.PageDown -> {
                val view = measured ?: return false
                val x = column ?: view.cursor(offset).left
                column = x
                view.page(offset, step, x, scroll.viewportSize)
            }
            Key.DirectionUp, Key.DirectionDown, Key.NumPadDirectionUp, Key.NumPadDirectionDown -> {
                val view = layout?.takeIf { it.source == text } ?: return false
                val x = column ?: view.cursor(offset).left
                val position = view.vertical(offset, step, x)
                column = x.takeIf { current == null && text.quoteAt(position) == null }
                position
            }
            Key.DirectionLeft, Key.DirectionRight, Key.NumPadDirectionLeft, Key.NumPadDirectionRight,
            Key.Backspace, Key.Delete, Key.NumPadDelete -> {
                column = null
                val deleting = event.key == Key.Backspace || event.key == Key.Delete || event.key == Key.NumPadDelete
                val neighbour = if (step < 0) offset - 1 else offset
                val crossing = text.getOrNull(neighbour) == QuoteMarker
                val distance = if (step < 0) text.breakBefore(offset) else text.breakAt(offset)
                val across = offset + step * distance
                val boundary = distance > 0 && (current != null || text.quoteAt(across) != null)
                when {
                    deleting -> {
                        val range = when {
                            !selection.collapsed -> selection
                            crossing -> TextRange(offset, offset + step)
                            boundary -> TextRange(offset, across)
                            else -> {
                                // Some backends delete the last scalar of a composed
                                // character instead of the whole displayed unit.
                                val adjacent = offset + step
                                val cluster = text.characterBoundary(adjacent, step)
                                if (cluster == offset || cluster == adjacent) return false
                                TextRange(offset, cluster)
                            }
                        }
                        state.editDraft(draft.replace(range, ""))
                        return true
                    }
                    !extend && !selection.collapsed -> if (step < 0) selection.min else selection.max
                    crossing -> offset + step
                    boundary -> across
                    extend -> stops.throughMarkup(offset, step) ?: return false
                    else -> return false
                }
            }
            else -> return false
        }
        select(TextRange(if (extend) selection.start else target, target))
        return true
    }

    fun gestures(): Modifier = Modifier.pointerInput(this) {
        draftGestures(ui, scroll, { layout }, ::keepWordAtPointer) {
            column = null
            if (it != null) wrappedEnd = null
            pointer = it
        }
    }
}
