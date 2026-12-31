package ru.aequicor.uikit.chat

import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.input.TextFieldValue

data class CompletionQuery(
    val chatId: String,
    val trigger: Char,
    val term: String,
    val range: TextRange,
)

sealed interface CompletionAction {
    data class Insert(val text: String) : CompletionAction
    data class Link(val url: String) : CompletionAction
    data class Attach(val file: ChatFile) : CompletionAction
    /** The screen handles this command, optionally providing a replacement for the typed token. */
    data class Custom(val id: String, val replacement: String = "") : CompletionAction
}

data class CompletionItem(
    val id: String,
    val title: String,
    val category: String,
    val action: CompletionAction,
    val detail: String? = null,
)

class CompletionSource(
    val triggers: Set<Char>,
    val search: suspend (CompletionQuery) -> List<CompletionItem>,
) {
    init { require(triggers.isNotEmpty() && triggers.none { it.isWhitespace() || it == QuoteMarker }) }
}

internal fun findCompletion(chatId: String, field: TextFieldValue, triggers: Set<Char>): CompletionQuery? {
    if (triggers.isEmpty() || field.composition != null || !field.selection.collapsed) return null
    val text = field.text
    val caret = field.selection.end
    var start = caret
    fun part(c: Char) = !c.isWhitespace() && c != QuoteMarker && c !in triggers && c !in "[](){}<>,;!?"
    while (start > 0 && part(text[start - 1])) start--
    if (start == 0 || text[start - 1] !in triggers) return null
    val trigger = text[start - 1]
    val before = text.getOrNull(start - 2)
    if (before != null && !before.isWhitespace() && before !in "([{" && before != QuoteMarker) return null
    if (trigger == '#' && text.getOrNull(start)?.let { it == '#' || it.isWhitespace() } == true) return null
    val prefix = text.substring(0, start - 1)
    val line = prefix.substringAfterLast('\n')
    if (line.count { it == '`' } % 2 != 0 || line.lastIndexOf("](") > line.lastIndexOf(')')) return null
    if (prefix.lineSequence().count { it.trimStart().startsWith("```") || it.trimStart().startsWith("~~~") } % 2 != 0) return null
    var end = caret
    while (end < text.length && part(text[end])) end++
    return CompletionQuery(chatId, trigger, text.substring(start, caret), TextRange(start - 1, end))
}

internal fun CompletionItem.insertInto(draft: ChatDraft, range: TextRange): ChatDraft {
    val token = when (val selection = action) {
        is CompletionAction.Attach -> ""
        is CompletionAction.Custom -> selection.replacement
        is CompletionAction.Insert -> selection.text
        is CompletionAction.Link -> {
            val label = title.replace("\\", "\\\\").replace("[", "\\[").replace("]", "\\]")
            val uri = selection.url.replace(" ", "%20").replace(")", "%29").replace("(", "%28")
            "[$label]($uri)"
        }
    }
    val suffix = if (token.isNotEmpty() && range.max == draft.text.length && !token.last().isWhitespace()) " " else ""
    val edited = draft.replace(range, token + suffix)
    return if (action is CompletionAction.Attach) {
        edited.copy(files = (draft.files + action.file).distinctBy { it.id })
    } else edited
}
