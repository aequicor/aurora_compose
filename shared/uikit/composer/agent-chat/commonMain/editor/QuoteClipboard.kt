@file:OptIn(androidx.compose.ui.ExperimentalComposeUiApi::class)

package ru.aequicor.uikit.chat

import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.ClipEntry
import androidx.compose.ui.platform.Clipboard
import androidx.compose.ui.platform.LocalClipboard
import kotlinx.coroutines.CoroutineStart
import kotlinx.coroutines.launch
import ru.aequicor.uikit.primitives.markdown.MarkdownInk
import ru.aequicor.uikit.primitives.markdown.markdownInk
import ru.aequicor.uikit.i18n.ai_chat.AuroraStrings as S

@Composable
internal fun rememberDraftClipboard(ui: ChatUi, draft: ChatDraft): DraftClipboard {
    val system = LocalClipboard.current
    val ink = markdownInk()
    // Foundation collapses the selection before writing a native menu copy/cut.
    val selected = draft.takeIf { it.includesQuote() }
    return remember(ui, system, ink, selected) { DraftClipboard(ui, system, ink, selected) }
}

private fun ChatDraft.includesQuote(): Boolean = quotes.isNotEmpty() && !selection.collapsed &&
    text.indexOf(QuoteMarker, selection.min) in selection.min until selection.max

/** Never export object markers. Plain-text destinations receive the same Markdown fallback
 * as a host receiving the draft. Preserve the original selection on every copy, even
 * when the active end has just moved past a reference. Native paste stays in Foundation. */
internal class DraftClipboard(
    private val ui: ChatUi,
    private val system: Clipboard,
    private val ink: MarkdownInk,
    private val selected: ChatDraft?,
) : Clipboard by system {
    override suspend fun setClipEntry(clipEntry: ClipEntry?) {
        if (clipEntry == null || selected == null) system.setClipEntry(clipEntry)
        else copy(selected)
    }

    private suspend fun copy(draft: ChatDraft): Boolean {
        val markdown = draft.selectedMarkdown(draft.selection)
        return ui.copyFormatted(system, ink, markdown, markdown)
    }

    private fun finishCut(draft: ChatDraft) {
        // A delayed clipboard write must not remove the user's next edit.
        if (ui.state.draft == draft) ui.state.editDraft(draft.replace(draft.selection, ""))
    }

    fun copySelection(cut: Boolean): Boolean {
        val draft = ui.state.draft
        if (draft.selection.collapsed) return false
        ui.scope.launch(start = CoroutineStart.UNDISPATCHED) {
            if (copy(draft) && cut) finishCut(draft)
        }
        return true
    }

    /** A native browser clipboard event accepts data only during its synchronous dispatch. */
    fun transferSelection(cut: Boolean, write: (MessageClip.Formatted) -> Boolean) {
        val draft = ui.state.draft
        if (draft.selection.collapsed) return
        val copied = try {
            val markdown = draft.selectedMarkdown(draft.selection)
            write(formattedClip(ink, markdown, markdown))
        } catch (_: Exception) {
            false
        }
        if (!copied) ui.notice = S.ChatClipboardFailed
        else if (cut) finishCut(draft)
    }
}
