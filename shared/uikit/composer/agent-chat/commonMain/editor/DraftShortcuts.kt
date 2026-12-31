package ru.aequicor.uikit.chat

import androidx.compose.ui.input.key.*
import androidx.compose.ui.text.TextRange
import ru.aequicor.uikit.primitives.markdown.breakAt
import ru.aequicor.uikit.primitives.markdown.breakBefore

private enum class UnitOfMovement { Word, Line, Paragraph, Document }

/** Handle only editor commands. Keep composition, AltGr and system shortcuts in the host. */
internal fun ChatDraft.moveOrDelete(
    event: DraftKey,
    stops: SelectionStops,
    view: QuoteLayout?,
    fromWrappedEnd: Boolean,
): ChatDraft? {
    val alt = event.isAltPressed
    val meta = event.isMetaPressed
    val ctrl = event.isCtrlPressed
    val extend = event.isShiftPressed
    val key = event.key
    if (ctrl && alt || meta && (alt || ctrl)) return null
    val deleting = key == Key.Backspace || key == Key.Delete || key == Key.NumPadDelete
    val horizontal = key == Key.DirectionLeft || key == Key.DirectionRight ||
        key == Key.NumPadDirectionLeft || key == Key.NumPadDirectionRight
    val vertical = key == Key.DirectionUp || key == Key.DirectionDown ||
        key == Key.NumPadDirectionUp || key == Key.NumPadDirectionDown
    val home = key == Key.MoveHome || key == Key.NumPadMoveHome
    val end = key == Key.MoveEnd || key == Key.NumPadMoveEnd
    val unit = when {
        home || end -> if (ctrl || meta) UnitOfMovement.Document else UnitOfMovement.Line
        meta && vertical -> UnitOfMovement.Document
        meta && (horizontal || deleting) -> UnitOfMovement.Line
        (ctrl || alt) && (horizontal || deleting) -> UnitOfMovement.Word
        (ctrl || alt) && vertical -> UnitOfMovement.Paragraph
        else -> return null
    }
    if (deleting && !selection.collapsed) return replace(selection, "")
    val offset = selection.end
    val negative = home || key == Key.DirectionLeft || key == Key.NumPadDirectionLeft ||
        key == Key.DirectionUp || key == Key.NumPadDirectionUp || key == Key.Backspace
    val backward = if (horizontal && view?.rightToLeft(offset) == true) !negative else negative
    val direction = if (backward) -1 else 1
    val target = when (unit) {
        UnitOfMovement.Word -> {
            val separator = if (backward) text.breakBefore(offset) else text.breakAt(offset)
            // Deleting at a physical line break must never consume a word or
            // a protected reference from the other paragraph in the same edit.
            if (deleting && separator > 0) offset + direction * separator
            else stops.word(offset, direction, view)
        }
        UnitOfMovement.Document -> if (backward) 0 else text.length
        UnitOfMovement.Line -> {
            val paragraph = text.paragraphAt(offset)
            view?.lineEdge(offset, backward, paragraph, fromWrappedEnd) ?: if (backward) paragraph.min else paragraph.max
        }
        UnitOfMovement.Paragraph -> text.paragraphEdge(offset, backward)
    }
    if (deleting) {
        if (target == offset) return this
        return replace(stops.deletion(TextRange(offset, target)), "")
    }
    val endOffset = if (extend && unit == UnitOfMovement.Word && quotes.isNotEmpty())
        text.contractAtQuote(selection, target) else target
    val next = TextRange(if (extend) selection.start else endOffset, endOffset)
    return if (selection == next) this else copy(selection = next)
}

/**
 * A word can take the whitespace in front of it on the way out. On the
 * return trip a quote must give that separator back, even when approached
 * from the next paragraph. Never step across the fixed end of the selection
 * or alter ordinary spaces between words. The draft itself stays intact.
 */
private fun String.contractAtQuote(previous: TextRange, target: Int): Int {
    val anchor = previous.start
    if (previous.collapsed || target !in previous.min..previous.max || target == anchor) return target
    val forward = previous.reversed
    val step = if (forward) 1 else -1
    var edge = target
    while (edge != anchor) {
        val next = if (forward) edge else edge - 1
        if (getOrNull(next)?.isWhitespace() != true) break
        edge += step
    }
    if (edge == target) return target
    val left = minOf(edge, target)
    val right = maxOf(edge, target)
    return if (getOrNull(left - 1) == QuoteMarker || getOrNull(right) == QuoteMarker) edge else target
}

internal fun String.paragraphAt(offset: Int): TextRange {
    quoteAt(offset)?.let { return TextRange(it, it + 1) }
    var from = offset
    var to = offset
    while (from > 0 && breakBefore(from) == 0 && this[from - 1] != QuoteMarker) from--
    while (to < length && breakAt(to) == 0 && this[to] != QuoteMarker) to++
    return TextRange(from, to)
}

private fun String.paragraphEdge(offset: Int, backward: Boolean): Int {
    val current = paragraphAt(offset)
    if (backward) {
        if (offset > current.min || offset == 0) return current.min
        return paragraphAt(offset - breakBefore(offset).coerceAtLeast(1)).min
    }
    if (offset < current.max || offset == length) return current.max
    return paragraphAt(offset + breakAt(offset).coerceAtLeast(1)).max
}
