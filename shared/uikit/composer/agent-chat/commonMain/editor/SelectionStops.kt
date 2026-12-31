package ru.aequicor.uikit.chat

import androidx.compose.ui.text.TextRange
import ru.aequicor.uikit.primitives.markdown.Format
import ru.aequicor.uikit.primitives.markdown.MarkdownDocument
import ru.aequicor.uikit.primitives.markdown.characterBoundary

/**
 * The actual document retains Markdown syntax. A selection arrow moves by a
 * visible character, including any surrounding hidden marks in the source
 * interval. A move in the opposite direction must reach the same boundary.
 */
internal class SelectionStops(private val document: MarkdownDocument) {
    private val source = document.source
    private class Hidden(val from: Int, val until: Int, val opening: Boolean)

    private val hidden = buildList {
        for (mark in document.decorations) {
            val prefixVisible = when (mark.format) {
                Format.Bullet, Format.Task, Format.Quote -> mark.value.isNotEmpty()
                else -> false
            }
            if (!prefixVisible && mark.range.min < mark.content.min) {
                add(Hidden(mark.range.min, mark.content.min, true))
            }
            if (mark.content.max < mark.range.max) add(Hidden(mark.content.max, mark.range.max, false))
        }
    }


    /** Deleting from inside a span preserves its delimiters and URL. From
     * outside, a range covering the whole span may remove the pair together. */
    fun deletion(range: TextRange): TextRange {
        var start = range.min
        var end = range.max
        for (mark in document.decorations) {
            val outer = mark.range
            val inner = mark.content
            if (inner.min <= outer.min || inner.max >= outer.max ||
                start <= outer.min && end >= outer.max) continue
            if (start <= outer.min && end in inner.min..inner.max) start = inner.min
            if (end >= outer.max && start in inner.min..inner.max) end = inner.max
        }
        return if (range.reversed) TextRange(end, start) else TextRange(start, end)
    }

    private fun skipHidden(start: Int, direction: Int, entering: Boolean): Int {
        var position = start
        val forward = direction > 0
        while (true) {
            val index = if (forward) position else position - 1
            val mark = hidden.firstOrNull {
                index in it.from until it.until && (entering || it.opening != forward)
            } ?: return position
            position = if (forward) mark.until else mark.from
        }
    }

    /** Leave ordinary single-character navigation to Foundation. */
    fun throughMarkup(offset: Int, direction: Int): Int? {
        if (hidden.isEmpty()) return null
        val start = skipHidden(offset, direction, entering = true)
        val boundary = source.characterBoundary(start + direction, direction)
        val end = skipHidden(boundary, direction, entering = false)
        return end.takeIf { start != offset || end != boundary }
    }

    /**
     * The rendered row can contain hundreds of spaces for one reference. Word
     * offsets belong to the document, independent of that row's measured width.
     * Whitespace precedes the next stop, punctuation and references stand alone.
     */
    fun word(offset: Int, direction: Int, view: QuoteLayout?): Int {
        val forward = direction > 0
        fun adjacent(position: Int) = if (forward) position else position - 1
        var at = offset
        while (true) {
            at = skipHidden(at, direction, entering = true)
            val index = adjacent(at)
            if (index !in source.indices) return at
            if (!source[index].isWhitespace()) break
            at += direction
        }
        var index = adjacent(at)
        if (source[index] == QuoteMarker) return at + direction
        // At the beginning of a qualified name's second part, Mac word-left
        // crosses the separator and reaches the start of the preceding name.
        // A standalone symbol, emoji or punctuation beside whitespace has its own stop.
        if (!forward && at == offset && source[index].isWordJoiner() &&
            source.getOrNull(index - 1)?.isIdentifierPart() == true &&
            source.getOrNull(at)?.isIdentifierPart() == true) {
            at--
            index--
        }
        val first = source.characterBoundary(at + direction, direction)
        if (!source[index].isIdentifierPart()) return skipHidden(first, direction, entering = false)

        // Keep native boundaries for languages that do not separate words with
        // spaces. Do not let a platform span join names across a dot or a quote.
        val edge = view?.wordLimit(index, forward) ?: if (forward) source.length else 0
        var end = first
        while (if (forward) end < edge else end > edge) {
            val next = adjacent(end)
            if (next !in source.indices || !source[next].isIdentifierPart() ||
                hidden.any { next in it.from until it.until }) break
            end = source.characterBoundary(end + direction, direction)
        }
        return skipHidden(end, direction, entering = false)
    }
}

private fun Char.isIdentifierPart(): Boolean = isLetterOrDigit() || this == '_' ||
    category == CharCategory.NON_SPACING_MARK || category == CharCategory.COMBINING_SPACING_MARK

private fun Char.isWordJoiner(): Boolean = category == CharCategory.OTHER_PUNCTUATION ||
    category == CharCategory.DASH_PUNCTUATION
