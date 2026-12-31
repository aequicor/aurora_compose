package ru.aequicor.uikit.chat

import androidx.compose.ui.text.TextRange
import ru.aequicor.uikit.primitives.markdown.*

private val listPrefix = Regex("""^([ \t]*)([-+*]|\d+[.)])([ \t]+)(\[[ xX]\][ \t]+)?""")
private val paragraphPrefix = Regex("""^([ \t]*)(#{1,6}|>|[-+*]|\d+[.)])([ \t]+)(\[[ xX]\][ \t]+)?""")

/** Lines touched by the range. Exclude a trailing row when only its preceding
 * break is selected. A fenced block and a reference have their own editor. */
internal fun ChatDraft.editableLines(document: MarkdownDocument): List<TextRange> {
    val lines = mutableListOf<TextRange>()
    var start = selection.min
    while (start > 0 && text.breakBefore(start) == 0) start--
    var block = 0
    do {
        var end = start
        while (end < text.length && text.breakAt(end) == 0) end++
        while (block < document.blocks.size && document.blocks[block].range.max <= start) block++
        val protected = document.blocks.getOrNull(block)?.range?.min?.let { it < end } == true ||
            document.blockAt(start)?.let { it.kind != BlockKind.Reference && start < it.range.max } == true
        if (!protected) lines += TextRange(start, end)
        if (end == text.length) break
        start = end + text.breakAt(end)
    } while (start < selection.max)
    return lines
}

private data class LinePrefix(
    val from: Int,
    val to: Int,
    val command: DraftCommand?,
)

private fun String.prefixFor(range: TextRange): LinePrefix {
    val line = substring(range.min, range.max)
    val prefix = paragraphPrefix.find(line)
    val indent = line.takeWhile { it == ' ' || it == '\t' }.length
    val at = range.min + indent
    if (prefix == null) return LinePrefix(at, at, null)
    val marker = prefix.groupValues[2]
    val command = when {
        marker == ">" -> DraftCommand.Quote
        marker == "#" -> DraftCommand.Heading1
        marker == "##" -> DraftCommand.Heading2
        marker == "###" -> DraftCommand.Heading3
        marker.startsWith("#") -> DraftCommand.Paragraph
        prefix.groupValues[4].isNotEmpty() -> DraftCommand.Task
        marker.first().isDigit() -> DraftCommand.Number
        else -> DraftCommand.Bullet
    }
    return LinePrefix(at, range.min + prefix.value.length, command)
}

internal fun ChatDraft.formatLines(command: DraftCommand, document: MarkdownDocument): ChatDraft {
    val lines = editableLines(document)
    if (command == DraftCommand.Indent || command == DraftCommand.Outdent) {
        val edits = lines.mapNotNull { range ->
            val line = text.substring(range.min, range.max)
            if (listPrefix.find(line) == null) return@mapNotNull null
            if (command == DraftCommand.Indent) DraftPatch(range.min, range.min, "  ")
            else {
                val count = if (line.startsWith('\t')) 1 else line.take(2).takeWhile { it == ' ' }.length
                if (count == 0) null else DraftPatch(range.min, range.min + count, "")
            }
        }
        return patch(edits)
    }
    val prefixes = lines.map { text.prefixFor(it) }
    val remove = command == DraftCommand.Paragraph || prefixes.all { it.command == command }
    val edits = prefixes.mapIndexed { index, row ->
        val replacement = when {
            remove -> ""
            command == DraftCommand.Heading1 -> "# "
            command == DraftCommand.Heading2 -> "## "
            command == DraftCommand.Heading3 -> "### "
            command == DraftCommand.Bullet -> "- "
            command == DraftCommand.Number -> "${index + 1}. "
            command == DraftCommand.Quote -> "> "
            command == DraftCommand.Task && row.command == command -> text.substring(row.from, row.to)
            command == DraftCommand.Task -> "- [ ] "
            else -> error("Expected a paragraph format")
        }
        DraftPatch(row.from, row.to, replacement)
    }
    return patch(edits)
}

/** Continue an ordered, unordered or task list. The empty item must be
 * empty on both sides of the caret. Code and tables keep literal line breaks. */
internal fun ChatDraft.newLine(): ChatDraft {
    if (!selection.collapsed) return replace(selection, "\n")
    val cursor = selection.end
    val current = text.paragraphAt(cursor)
    val line = text.substring(current.min, current.max)
    val prefix = listPrefix.find(line) ?: return replace(selection, "\n")
    val markerEnd = current.min + prefix.value.length
    if (cursor < markerEnd || parseDocument(text, quotes).blockAt(cursor) != null) return replace(selection, "\n")
    if (line == prefix.value) return replace(current, "")
    val (indent, item, gap, task) = prefix.destructured
    val next = item.dropLast(1).toLongOrNull()?.takeIf { it < Long.MAX_VALUE }?.let {
        "${it + 1}${item.last()}"
    } ?: item
    val check = if (task.isNotEmpty()) "[ ] " else ""
    return replace(selection, "\n$indent$next$gap$check")
}

internal fun ChatDraft.indentList(outdent: Boolean): ChatDraft =
    formatted(if (outdent) DraftCommand.Outdent else DraftCommand.Indent)
