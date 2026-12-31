package ru.aequicor.uikit.chat

import androidx.compose.ui.text.TextRange
import ru.aequicor.uikit.primitives.markdown.BlockKind
import ru.aequicor.uikit.primitives.markdown.Decoration
import ru.aequicor.uikit.primitives.markdown.MarkdownDocument

private val Decoration.paired: Boolean
    get() = !content.collapsed && range.min < content.min && content.max < range.max

/**
 * A hidden pair can share a caret stop with the first/last glyph. Across a
 * reference the two ends cannot belong to the same span. Include both marks
 * for a complete word (including a link's destination), or neither when only
 * touching the word. Do not change the range of a single double-click.
 */
internal fun MarkdownDocument.coverQuotedWords(selection: TextRange): TextRange {
    if (selection.collapsed || decorations.isEmpty() || blocks.none {
            it.kind == BlockKind.Reference && it.range.min in selection.min until selection.max
        }) return selection
    var from = selection.min
    var to = selection.max
    // Nested emphasis and links can have several boundaries at one glyph.
    do {
        val oldFrom = from
        val oldTo = to
        for (mark in decorations) {
            if (!mark.paired) continue
            from = when (from) {
                mark.content.min -> mark.range.min
                mark.content.max -> mark.range.max
                else -> from
            }
            to = when (to) {
                mark.content.max -> mark.range.max
                mark.content.min -> mark.range.min
                else -> to
            }
        }
    } while (oldFrom != from || oldTo != to)
    return when {
        from == selection.min && to == selection.max -> selection
        selection.reversed -> TextRange(to, from)
        else -> TextRange(from, to)
    }
}

/**
 * A character drag may stop *inside* a formatted word. A copy must close
 * the selected part and an edit must reopen the part that remains. Keep
 * literal whitespace outside the marks and retain the original delimiters.
 */
internal class QuoteSlice(
    val range: TextRange,
    val editRange: TextRange,
    val beforeEdit: String,
    val afterEdit: String,
    private val open: String,
    private val close: String,
) {
    fun copyOf(content: String): String {
        val start = if (open.isEmpty()) 0 else content.indexOfFirst { !it.horizontalSpace() }
        val end = if (close.isEmpty()) content.length else content.indexOfLast { !it.horizontalSpace() } + 1
        if (start < 0 || end <= start) return content
        return content.substring(0, start) + open + content.substring(start, end) + close + content.substring(end)
    }
}

private fun Char.horizontalSpace() = this == ' ' || this == '\t'

/** Parse only for a copy or replacement crossing an object, never on each pointer move. */
internal fun ChatDraft.quoteSlice(selection: TextRange): QuoteSlice? {
    if (quotes.isEmpty() || selection.collapsed ||
        text.indexOf(QuoteMarker, selection.min) !in selection.min until selection.max) return null
    val document = parseDocument(text, quotes)
    if (document.decorations.isEmpty()) return null
    val range = document.coverQuotedWords(selection)
    fun enclosing(at: Int) = document.decorations.filter {
        it.paired && at > it.content.min && at < it.content.max
    }.sortedBy { it.range.min }
    val left = enclosing(range.min)
    val right = enclosing(range.max)
    if (left.isEmpty() && right.isEmpty() && range == selection) return null

    fun open(spans: List<Decoration>) =
        spans.joinToString("") { text.substring(it.range.min, it.content.min) }
    fun close(spans: List<Decoration>) =
        spans.asReversed().joinToString("") { text.substring(it.content.max, it.range.max) }
    var from = range.min
    var to = range.max
    if (left.isNotEmpty()) while (from > left.last().content.min && text[from - 1].horizontalSpace()) from--
    if (right.isNotEmpty()) while (to < right.last().content.max && text[to].horizontalSpace()) to++
    return QuoteSlice(
        range = range,
        editRange = TextRange(from, to),
        beforeEdit = close(left) + text.substring(from, range.min),
        afterEdit = text.substring(range.max, to) + open(right),
        open = open(left),
        close = close(right),
    )
}
