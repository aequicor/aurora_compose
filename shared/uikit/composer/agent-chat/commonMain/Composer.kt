package ru.aequicor.uikit.chat

import androidx.compose.foundation.layout.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.*
import androidx.compose.ui.window.Popup
import androidx.compose.ui.window.PopupPositionProvider
import androidx.compose.ui.window.PopupProperties
import kotlin.math.roundToInt
import ru.aequicor.uikit.icons.AuroraIcons
import ru.aequicor.uikit.theme.Aurora
import ru.aequicor.uikit.tokens.AuroraStrings as S

private class FormatPosition(val line: Rect, val gap: Int) : PopupPositionProvider {
    override fun calculatePosition(
        anchorBounds: IntRect, windowSize: IntSize, layoutDirection: LayoutDirection, popupContentSize: IntSize,
    ): IntOffset {
        val x = anchorBounds.left + line.center.x.roundToInt() - popupContentSize.width / 2
        val above = anchorBounds.top + line.top.roundToInt() - gap - popupContentSize.height
        val below = anchorBounds.top + line.bottom.roundToInt() + gap
        val y = if (above >= 0) above else below
        return IntOffset(x.coerceIn(0, (windowSize.width - popupContentSize.width).coerceAtLeast(0)),
            y.coerceIn(0, (windowSize.height - popupContentSize.height).coerceAtLeast(0)))
    }
}

@Composable
internal fun SelectionFormatMenu(ui: ChatUi, line: Rect, controller: ChatMenuState, dismiss: () -> Unit) {
    val gap = with(LocalDensity.current) { Aurora.spacing.extraSmall.roundToPx() }
    Popup(
        popupPositionProvider = remember(line, gap) { FormatPosition(line, gap) },
        onDismissRequest = { if (!controller.open) dismiss() },
        properties = PopupProperties(focusable = false, dismissOnClickOutside = !controller.open),
    ) {
        Box(Modifier.padding(4.dp).chatIsland(Aurora.shapes.small, glass = true)) {
            ChatMenu(AuroraIcons.Type, S.ChatFormat.text, formatOptions(ui),
                Modifier.testTag("chat-format"), controller = controller)
        }
    }
}

@Composable
private fun formatOptions(ui: ChatUi): List<ChatOption> {
    val state = ui.state
    fun update(draft: ChatDraft) {
        state.editDraft(draft)
        ui.focusInput()
    }
    fun surround(mark: String) {
        val draft = state.draft
        val selection = draft.selection
        val text = draft.text.substring(selection.min, selection.max)
        if (selection.collapsed || QuoteMarker in text) return
        val next = draft.replace(selection, mark + text + mark)
        val caret = next.selection.end - mark.length
        update(next.copy(selection = TextRange(caret - text.length, caret)))
    }
    return listOf(
        ChatOption(S.ChatBold.text) { surround("**") },
        ChatOption(S.ChatItalic.text) { surround("*") },
        ChatOption(S.CodeTab.text, AuroraIcons.Code) { surround("`") },
        ChatOption(S.ChatList.text, AuroraIcons.Tasks) {
            val draft = state.draft
            val from = draft.text.take(draft.selection.min).lastIndexOf('\n') + 1
            update(draft.replace(TextRange(from), "- "))
        },
        ChatOption(S.ChatIndent.text) { update(state.draft.indentList(false)) },
        ChatOption(S.ChatOutdent.text) { update(state.draft.indentList(true)) },
        ChatOption(S.ChatUndo.text, AuroraIcons.ChevronLeft) { state.undo(); ui.focusInput() },
        ChatOption(S.ChatRedo.text, AuroraIcons.ChevronRight) { state.redo(); ui.focusInput() },
    )
}
