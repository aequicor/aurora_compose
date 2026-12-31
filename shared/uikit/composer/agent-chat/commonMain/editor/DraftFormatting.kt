package ru.aequicor.uikit.chat

import androidx.compose.ui.input.key.*
import androidx.compose.ui.text.TextRange
import ru.aequicor.uikit.primitives.markdown.*

/** One command vocabulary for the menu, desktop shortcuts and hardware keyboards. */
internal enum class DraftCommand(val mark: Format? = null) {
    Bold(Format.Strong), Italic(Format.Italic), Strike(Format.Strike), Code(Format.Code),
    Underline(Format.Underline), Link(Format.Link),
    Clear, Bullet, Number, Task, Quote, Heading1, Heading2, Heading3, Paragraph, Indent, Outdent,
}

internal fun KeyEvent.draftCommand(): DraftCommand? {
    if (isCtrlPressed == isMetaPressed) return null
    if (isAltPressed) {
        // A printable AltGr combination is text, not a formatting shortcut.
        if (isShiftPressed || isCtrlPressed && utf16CodePoint > 32 && utf16CodePoint !in 48..57) return null
        return when (key) {
            Key.One -> DraftCommand.Heading1
            Key.Two -> DraftCommand.Heading2
            Key.Three -> DraftCommand.Heading3
            else -> null
        }
    }
    return if (isShiftPressed) when (key) {
        Key.X -> DraftCommand.Strike
        Key.Seven -> DraftCommand.Number
        Key.L, Key.Eight -> DraftCommand.Bullet
        Key.Nine -> DraftCommand.Task
        Key.M -> if (isCtrlPressed) DraftCommand.Outdent else null
        else -> null
    } else when (key) {
        Key.B -> DraftCommand.Bold
        Key.I -> DraftCommand.Italic
        Key.U -> DraftCommand.Underline
        Key.Grave -> DraftCommand.Code
        Key.K -> DraftCommand.Link
        Key.Backslash -> DraftCommand.Clear
        Key.RightBracket -> DraftCommand.Indent
        Key.LeftBracket -> DraftCommand.Outdent
        Key.M -> if (isCtrlPressed) DraftCommand.Indent else null
        else -> null
    }
}

/** A source interval and its replacement. Changes in one command are applied
 * to the same input and committed as a single undo step. */
internal data class DraftPatch(val from: Int, val to: Int, val value: String)

internal fun ChatDraft.patch(
    edits: List<DraftPatch>,
    selection: TextRange = this.selection,
    includeClosing: Boolean = true,
): ChatDraft {
    if (edits.isEmpty()) return this
    val ordered = edits.sortedBy { it.from }
    val updated = buildString {
        var copied = 0
        for (edit in ordered) {
            require(edit.from >= copied && edit.to in edit.from..this@patch.text.length)
            append(this@patch.text, copied, edit.from)
            append(edit.value)
            copied = edit.to
        }
        append(this@patch.text, copied, this@patch.text.length)
    }
    fun move(offset: Int, atEnd: Boolean): Int {
        var shift = 0
        for ((from, to, replacement) in ordered) {
            if (offset < from || offset == from && from == to && atEnd && !includeClosing) break
            if (offset < to) return from + shift + replacement.length
            shift += replacement.length - (to - from)
        }
        return offset + shift
    }
    val start = move(selection.min, false)
    val end = move(selection.max, true)
    return copy(text = updated, selection = if (selection.reversed) TextRange(end, start) else TextRange(start, end))
}

internal fun ChatDraft.formatted(
    command: DraftCommand,
    document: MarkdownDocument = parseDocument(text, quotes),
): ChatDraft {
    if (command.mark == null && command != DraftCommand.Clear) return formatLines(command, document)
    if (command == DraftCommand.Clear) {
        val ranges = document.decorations.filter { mark ->
            mark.format in removableStyles && (if (selection.collapsed) selection.end in mark.content.min..mark.content.max
                else selection.min <= mark.content.min && selection.max >= mark.content.max)
        }
        return patch(ranges.flatMap { it.delimiters() }.distinct())
    }
    val caret = selection.end
    val active = document.decorations.filter { it.format == command.mark }.firstOrNull {
        if (selection.collapsed) caret in it.content.min..it.content.max
        else selection.min >= it.range.min && selection.max <= it.range.max
    }
    if (command == DraftCommand.Link) return editLink(document, active)
    if (active != null) return patch(active.delimiters())
    if (selection.collapsed) return this

    val parts = editableLines(document).mapNotNull { line ->
        var from = maxOf(line.min, selection.min)
        var to = minOf(line.max, selection.max)
        while (from < to && text[from].isWhitespace()) from++
        while (to > from && text[to - 1].isWhitespace()) to--
        if (from >= to || document.decorations.any {
                it.format == Format.Code && from < it.range.max && to > it.range.min && command != DraftCommand.Code
            }) return@mapNotNull null
        TextRange(from, to)
    }
    if (parts.isEmpty()) return this
    val edits = mutableListOf<DraftPatch>()
    val marks = parts.map { range ->
        document.decorations.firstOrNull {
            it.format == command.mark && range.min in it.range.min..it.content.min &&
                range.max in it.content.max..it.range.max
        }
    }
    val remove = marks.all { it != null }
    parts.forEachIndexed { index, range ->
        val mark = marks[index]
        if (remove) edits += checkNotNull(mark).delimiters()
        else if (mark == null) {
            val (start, end) = command.delimiters(text.substring(range.min, range.max))
            edits += DraftPatch(range.min, range.min, start)
            edits += DraftPatch(range.max, range.max, end)
        }
    }
    val first = parts.first().min
    val last = parts.last().max
    val trimmed = if (selection.reversed) TextRange(last, first) else TextRange(first, last)
    return patch(edits, trimmed, includeClosing = false)
}

private val removableStyles = setOf(Format.Strong, Format.Italic, Format.Strike, Format.Underline, Format.Code)

private fun Decoration.delimiters() = listOf(
    DraftPatch(range.min, content.min, ""),
    DraftPatch(content.max, range.max, ""),
)

private fun DraftCommand.delimiters(value: String): Pair<String, String> {
    val delimiter = when (this) {
        DraftCommand.Bold -> "**"
        DraftCommand.Italic -> "*"
        DraftCommand.Strike -> "~~"
        DraftCommand.Underline -> return "<u>" to "</u>"
        DraftCommand.Code -> {
            val ticks = "`".repeat((Regex("`+").findAll(value).maxOfOrNull { it.value.length } ?: 0) + 1)
            if (value.startsWith('`') || value.endsWith('`')) return "$ticks " to " $ticks"
            ticks
        }
        else -> error("Expected an inline format")
    }
    return delimiter to delimiter
}

private fun ChatDraft.editLink(document: MarkdownDocument, existing: Decoration?): ChatDraft {
    if (existing != null) {
        val address = existing.value
        val from = text.indexOf(address, existing.content.max)
        if (from < 0 || from + address.length > existing.range.max) return this
        return copy(selection = TextRange(from, from + address.length))
    }
    val part = text.substring(selection.min, selection.max)
    if (part.any { it == QuoteMarker || it == '\r' || it == '\n' || it == ']' } ||
        document.blocks.any { selection.min < it.range.max && selection.max >= it.range.min } ||
        document.decorations.any { it.format == Format.Code && selection.min < it.range.max && selection.max >= it.range.min }
    ) return this
    val url = "https://"
    val inserted = "[$part]($url)"
    val updated = replace(selection, inserted)
    val start = updated.selection.end - inserted.length + 1
    val destination = start + part.length + 2
    return updated.copy(selection = if (part.isEmpty()) TextRange(start) else TextRange(destination, destination + url.length))
}
