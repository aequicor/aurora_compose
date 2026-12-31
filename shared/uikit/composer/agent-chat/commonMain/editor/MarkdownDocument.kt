package ru.aequicor.uikit.chat

import androidx.compose.runtime.Composable
import androidx.compose.ui.text.TextRange
import ru.aequicor.uikit.primitives.markdown.parseMarkdown
import ru.aequicor.uikit.theme.Aurora

@Composable
internal fun messageStyle() = Aurora.typography.body.copy(color = Aurora.colors.chatInk, platformStyle = null)

internal fun parseDocument(source: String, quotes: List<MessageReference> = emptyList()) =
    parseMarkdown(source, quotes.map { it.text })

private val listPrefix = Regex("""^(\s*)([-+*]|\d+[.)])(\s+)(\[[ xX]\]\s+)?""")

/** Continue a list on a soft break. An empty item ends the list. */
internal fun ChatDraft.newLine(): ChatDraft {
    if (!selection.collapsed) return replace(selection, "\n")
    val cursor = selection.end
    val line = text.take(cursor).substringAfterLast('\n')
    val prefix = listPrefix.find(line) ?: return replace(selection, "\n")
    if (line == prefix.value) return replace(TextRange(cursor - line.length, cursor), "")
    val (indent, item, sep, task) = prefix.destructured
    val next = item.dropLast(1).toIntOrNull()?.let { "${it + 1}${item.last()}" } ?: item
    return replace(selection, "\n$indent$next$sep" + if (task.isEmpty()) "" else "[ ] ")
}

internal fun ChatDraft.indentList(outdent: Boolean): ChatDraft {
    val first = text.take(selection.min).lastIndexOf('\n') + 1
    val last = text.indexOf('\n', selection.max).let { if (it == -1) text.length else it }
    val current = text.substring(first, last)
    val replacement = current.lines().joinToString("\n") { line ->
        when {
            listPrefix.find(line) == null -> line
            outdent -> line.drop(minOf(2, line.takeWhile { it == ' ' }.length))
            else -> "  $line"
        }
    }
    if (replacement == current) return this
    val delta = replacement.length - current.length
    return copy(text = text.replaceRange(first, last, replacement), selection = TextRange(maxOf(first, selection.max + delta)))
}
