package ru.aequicor.uikit.chat

import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.input.TextFieldValue
import ru.aequicor.uikit.primitives.markdown.breakAt
import ru.aequicor.uikit.primitives.markdown.breakBefore
import ru.aequicor.uikit.primitives.markdown.quoteMarkdown

/** A quote is one object in the editable buffer, irrespective of the preview height. */
const val QuoteMarker = '\uFFFC'

/** A location within a reply. Ranges are UTF-16 offsets in its displayed text. */
enum class MessagePart { Body, Interim, History, Step, Tool, Output, Attachment, Code }

data class MessageTarget(
    val part: MessagePart = MessagePart.Body,
    val stepId: String? = null,
    val eventId: String? = null,
    val fileId: String? = null,
    val range: TextRange? = null,
    val blockStart: Int? = null,
    val blockIndex: Int = 0,
    val offset: Int = 0,
)

/** A snapshot may mix prose, command output, and a diff in source order. */
data class ReferenceFragment(
    val text: String,
    val format: OutputKind = OutputKind.Markdown,
)

data class MessageReference(
    val sourceId: String?,
    val text: String,
    val author: String? = null,
    val target: MessageTarget = MessageTarget(),
    val format: OutputKind = OutputKind.Markdown,
    val fragments: List<ReferenceFragment> = emptyList(),
    val files: List<ChatFile> = emptyList(),
    /** Opaque key for the host. Never included in exported Markdown or clipboard text. */
    val sourceRevision: String? = null,
) {
    /** Match the source when a quote is also sent to a Markdown-only host. */
    internal fun asMarkdown(): String {
        if (fragments.isEmpty() && files.isEmpty()) return markdownBlock(text, format)
        return buildList {
            if (fragments.isEmpty() && text.isNotBlank()) add(markdownBlock(text, format))
            else fragments.forEach { add(markdownBlock(it.text, it.format)) }
            files.forEach { file -> if (fragments.isNotEmpty() || !text.contains(file.name)) add(file.name) }
        }.joinToString("\n\n")
    }

    private fun markdownBlock(text: String, format: OutputKind): String = when (format) {
        OutputKind.Markdown, OutputKind.Text -> text
        OutputKind.Code, OutputKind.Diff -> {
            val longest = Regex("`+").findAll(text).maxOfOrNull { it.value.length } ?: 0
            val ticks = "`".repeat(maxOf(3, longest + 1))
            val language = if (format == OutputKind.Diff) "diff" else ""
            "$ticks$language\n$text\n$ticks"
        }
    }
}

data class ChatDraft(
    val text: String = "",
    val quotes: List<MessageReference> = emptyList(),
    val files: List<ChatFile> = emptyList(),
    val replyTo: MessageReference? = null,
    val editingId: String? = null,
    val selection: TextRange = TextRange(text.length),
) {
    init {
        require(selection.min >= 0 && selection.max <= text.length)
        require(text.count { it == QuoteMarker } == quotes.size) { "Unpaired quote in draft" }
    }

    /** A faithful plain Markdown fallback for clients without structured references. */
    val markdown: String get() {
        if (quotes.isEmpty()) return text
        var index = 0
        return buildString {
            for (char in text) {
                if (char == QuoteMarker) append(quoteMarkdown(quotes[index++].asMarkdown())) else append(char)
            }
        }
    }

    fun canSend(features: ChatCapabilities): Boolean {
        if (!features.sendEnabled || !features.inputEnabled) return false
        if (files.isNotEmpty() && !features.attachments || quotes.isNotEmpty() && !features.quotes) return false
        if (files.any { it.issue(features) != null || it.progress != null || it.error != null }) return false
        return text.any { !it.isWhitespace() && it != QuoteMarker } ||
            features.quoteOnly && quotes.isNotEmpty() || features.attachmentOnly && files.isNotEmpty()
    }

    fun quote(reference: MessageReference): ChatDraft = quoteAll(listOf(reference))

    /** Insert an ordered selection as one undoable edit, one card per line. */
    fun quoteAll(references: List<MessageReference>): ChatDraft =
        if (references.isEmpty()) this
        else splice(selection, references.joinToString("\n") { QuoteMarker.toString() }, references).draft

    fun replace(range: TextRange, value: String): ChatDraft =
        splice(range, value.sanitizedText()).draft

    private fun splice(
        range: TextRange,
        value: String,
        inserted: List<MessageReference> = emptyList(),
        input: TextFieldValue? = null,
    ): DraftEdit {
        require(range.min >= 0 && range.max <= text.length)
        val slice = quoteSlice(range)
        var from = slice?.editRange?.min ?: range.min
        var to = slice?.editRange?.max ?: range.max
        val beforeCount = text.take(from).count { it == QuoteMarker }
        val afterCount = text.substring(to).count { it == QuoteMarker }
        val remaining = quotes.take(beforeCount) + inserted + quotes.takeLast(afterCount)

        // A row separator between a card and a non-empty neighbour cannot be joined.
        // Crossing it still moves the caret, including for IME delete-surrounding-text.
        val left = text.getOrNull(from - 1)
        val right = text.getOrNull(to)
        if (value.isEmpty() && !range.collapsed && selection.collapsed &&
            (left == QuoteMarker || right == QuoteMarker) && left != null && right != null &&
            !left.isBreak() && !right.isBreak() && to - from == text.breakAt(from)
        ) {
            return DraftEdit(copy(selection = TextRange(if (selection.end == to) from else to)))
        }
        // Drop just the row owned by the removed object(s). Keep user-authored blank lines.
        if (value.isEmpty() && from < to && text[from] == QuoteMarker && text[to - 1] == QuoteMarker) {
            if ((from == 0 || text.breakBefore(from) > 0) && text.breakAt(to) > 0) to += text.breakAt(to)
            else if (to == text.length) from -= text.breakBefore(from)
        }

        val previous = text.getOrNull(from - 1)
        val following = text.getOrNull(to)
        fun needsBreak(a: Char?, b: Char?) = a != null && b != null && !a.isBreak() && !b.isBreak() &&
            (a == QuoteMarker || b == QuoteMarker)
        val leading = slice?.beforeEdit.orEmpty() +
            if (needsBreak(previous, value.firstOrNull() ?: following)) "\n" else ""
        val trailing = (if (needsBreak(value.lastOrNull(), following)) "\n" else "") +
            slice?.afterEdit.orEmpty()
        val result = text.replaceRange(from, to, leading + value + trailing)
        // A break typed before a card creates a text row *above* it. On the other edge
        // that same break creates a text row below. Neither needs a second empty row.
        val beforeBreak = following == QuoteMarker && value.isNotEmpty() && value.breakAt(0) == value.length
        val caret = if (beforeBreak) from else from + leading.length + value.length

        // The incoming selection and composition use offsets in the unpadded edit.
        // A separator before the typed run shifts both boundaries, one after it shifts neither.
        fun adjust(offset: Int): Int = when {
            offset < range.min -> offset
            offset > range.min + value.length -> offset + result.length - (text.length - range.length + value.length)
            else -> from + leading.length + offset - range.min
        }
        fun adjustRange(r: TextRange) = TextRange(adjust(r.start), adjust(r.end))
        val next = when {
            input == null || beforeBreak && input.composition == null -> TextRange(caret)
            else -> adjustRange(input.selection)
        }
        return DraftEdit(copy(text = result, quotes = remaining, selection = next), input?.composition?.let(::adjustRange))
    }

    internal fun edit(next: TextFieldValue): ChatDraft = editField(next).draft

    internal fun editField(next: TextFieldValue): DraftEdit {
        if (next.text == text) return DraftEdit(copy(selection = next.selection), next.composition)
        val target = next.text
        // A delayed IME edit may arrive after the selection moved. Use it only to
        // disambiguate equivalent changes (e.g. deleting the second of two identical rows).
        val limit = minOf(text.length, target.length)
        var prefix = 0
        while (prefix < limit && text[prefix] == target[prefix]) prefix++
        var suffix = 0
        while (suffix < limit && text[text.lastIndex - suffix] == target[target.lastIndex - suffix]) suffix++
        val unchanged = minOf(limit, prefix + suffix)
        val start = minOf(selection.min, next.selection.min).coerceIn(unchanged - suffix, prefix)
        val tail = unchanged - start
        val range = TextRange(start, text.length - tail)
        val inserted = target.substring(start, target.length - tail).sanitizedText()
        return splice(range, inserted, input = next)
    }

    internal fun selectedMarkdown(range: TextRange): String {
        val slice = quoteSlice(range)
        val bounds = slice?.range ?: range
        val count = text.take(bounds.min).count { it == QuoteMarker }
        val selected = text.substring(bounds.min, bounds.max)
        val markdown = ChatDraft(selected, quotes.drop(count).take(selected.count { it == QuoteMarker })).markdown
        return slice?.copyOf(markdown) ?: markdown
    }
}

internal data class DraftEdit(val draft: ChatDraft, val composition: TextRange? = null)

private fun Char.isBreak() = this == '\n' || this == '\r'

internal class DraftHistory {
    private data class Edit(val text: String, val references: List<MessageReference>, val selection: TextRange) {
        constructor(draft: ChatDraft) : this(draft.text, draft.quotes, draft.selection)
        fun apply(to: ChatDraft) = to.copy(text = text, quotes = references, selection = selection)
    }
    private val undo = ArrayDeque<Edit>()
    private val redo = ArrayDeque<Edit>()

    fun push(draft: ChatDraft) {
        redo.clear()
        if (undo.size >= 100) undo.removeFirst()
        undo.addLast(Edit(draft))
    }

    fun undo(current: ChatDraft): ChatDraft? = undo.removeLastOrNull()?.let {
        redo.addLast(Edit(current))
        it.apply(current)
    }

    fun redo(current: ChatDraft): ChatDraft? = redo.removeLastOrNull()?.let {
        undo.addLast(Edit(current))
        it.apply(current)
    }

    fun clear() {
        undo.clear()
        redo.clear()
    }
}
