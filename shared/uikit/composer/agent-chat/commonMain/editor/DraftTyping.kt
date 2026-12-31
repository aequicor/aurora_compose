package ru.aequicor.uikit.chat

import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.input.TextFieldValue
import ru.aequicor.uikit.primitives.markdown.*

/**
 * An empty selection can arm a style for the next insertion. No marker enters
 * the sendable draft until there is real text. IME pre-edit stays unformatted
 * so that the keyboard keeps ownership of the exact composing range.
 */
internal class DraftTyping {
    private var waiting: Pending? = null

    private data class Pending(val original: ChatDraft, val styles: Set<DraftCommand>)

    fun cancel() { waiting = null }

    fun apply(command: DraftCommand, draft: ChatDraft): ChatDraft {
        val document = parseDocument(draft.text, draft.quotes)
        val caret = draft.selection.end
        val armed = waiting?.takeIf { it.original == draft }?.styles.orEmpty()
        cancel()
        if (command.mark == null || !draft.selection.collapsed || command == DraftCommand.Link) {
            return draft.formatted(command, document)
        }
        val mark = document.decorations.firstOrNull {
            command.mark == it.format && caret in it.content.min..it.content.max
        }
        if (mark != null) {
            // At a closing delimiter a second press ends styled typing without
            // stripping the style from the text already entered.
            return if (caret == mark.content.max) draft.copy(selection = TextRange(mark.range.max))
                else draft.formatted(command, document)
        }
        if (document.blocks.any { it.kind != BlockKind.Reference && caret in it.range.min..it.range.max } ||
            document.decorations.any { it.format == Format.Code && caret in it.content.min..it.content.max }) return draft
        val token = draft.text.enclosingWord(caret)
        if (token != null) {
            val changed = draft.copy(selection = token).formatted(command, document)
            return changed.copy(selection = TextRange(changed.selection.min + caret - token.min))
        }
        val styles = when {
            command in armed -> armed - command
            command == DraftCommand.Code -> setOf(command)
            else -> (armed - DraftCommand.Code) + command
        }
        if (styles.isNotEmpty()) waiting = Pending(draft, styles)
        return draft
    }

    fun edit(before: ChatDraft, input: TextFieldValue): DraftEdit {
        val result = before.editField(input)
        val pending = waiting ?: return result
        if (result.composition != null) return result
        val draft = result.draft
        if (draft == pending.original) return result
        cancel()
        val start = pending.original.selection.end
        val added = draft.text.length - pending.original.text.length
        if (added <= 0 || !draft.selection.collapsed || pending.original.quotes != draft.quotes ||
            !draft.text.startsWith(pending.original.text.take(start)) ||
            !draft.text.endsWith(pending.original.text.substring(start))) return result
        val range = TextRange(start, start + added)
        var formatted = draft.copy(selection = range)
        for (style in pending.styles) formatted = formatted.formatted(style)
        return DraftEdit(formatted.copy(selection = TextRange(formatted.selection.max)))
    }
}

private fun String.enclosingWord(at: Int): TextRange? {
    fun part(index: Int) = getOrNull(index)?.isLetterOrDigit() == true
    if (!part(at - 1) || !part(at)) return null
    var start = at
    var end = at
    while (part(start - 1)) start--
    while (part(end)) end++
    return TextRange(start, end)
}

internal fun ChatUi.applyFormat(command: DraftCommand) {
    val current = state.draft
    val result = typing.apply(command, current)
    if (result != current) state.editDraft(result)
}
