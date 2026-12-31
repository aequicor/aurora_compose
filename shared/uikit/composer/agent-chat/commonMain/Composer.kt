package ru.aequicor.uikit.chat

import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.*
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.*
import androidx.compose.ui.window.Popup
import androidx.compose.ui.window.PopupPositionProvider
import androidx.compose.ui.window.PopupProperties
import kotlin.math.roundToInt
import ru.aequicor.uikit.icons.AuroraIcons
import ru.aequicor.uikit.theme.Aurora
import ru.aequicor.uikit.i18n.ai_chat.AuroraStrings as S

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
                Modifier.preserveDraftSelection(ui).testTag("chat-format"), controller = controller)
        }
    }
}

/** A toolbar command or a pinned source must not collapse the
 * editor selection before a click is dispatched. Never consume the press. */
internal fun Modifier.preserveDraftSelection(ui: ChatUi): Modifier = pointerInput(ui) {
    awaitEachGesture {
        awaitFirstDown(requireUnconsumed = false, pass = PointerEventPass.Initial)
        ui.protectingDraftSelection = true
        try {
            do {
                val event = awaitPointerEvent(PointerEventPass.Final)
            } while (event.changes.any { it.pressed })
        } finally {
            ui.protectingDraftSelection = false
        }
    }
}

@Composable
private fun formatOptions(ui: ChatUi): List<ChatOption> {
    val state = ui.state
    fun apply(command: DraftCommand) {
        ui.applyFormat(command)
        ui.focusAfterMenu()
    }
    return listOf(
        ChatOption(S.ChatBold.text) { apply(DraftCommand.Bold) },
        ChatOption(S.ChatItalic.text) { apply(DraftCommand.Italic) },
        ChatOption(S.ChatUnderline.text) { apply(DraftCommand.Underline) },
        ChatOption(S.ChatStrike.text) { apply(DraftCommand.Strike) },
        ChatOption(S.CodeTab.text, AuroraIcons.Code) { apply(DraftCommand.Code) },
        ChatOption(S.ChatMakeLink.text, AuroraIcons.Link) { apply(DraftCommand.Link) },
        ChatOption(S.ChatList.text, AuroraIcons.Tasks) { apply(DraftCommand.Bullet) },
        ChatOption(S.ChatNumbered.text) { apply(DraftCommand.Number) },
        ChatOption(S.ChatChecklist.text) { apply(DraftCommand.Task) },
        ChatOption(S.ChatBlockQuote.text) { apply(DraftCommand.Quote) },
        ChatOption(S.ChatHeading1.text) { apply(DraftCommand.Heading1) },
        ChatOption(S.ChatHeading2.text) { apply(DraftCommand.Heading2) },
        ChatOption(S.ChatHeading3.text) { apply(DraftCommand.Heading3) },
        ChatOption(S.ChatParagraph.text) { apply(DraftCommand.Paragraph) },
        ChatOption(S.ChatIndent.text) { apply(DraftCommand.Indent) },
        ChatOption(S.ChatOutdent.text) { apply(DraftCommand.Outdent) },
        ChatOption(S.ChatClearMarkup.text) { apply(DraftCommand.Clear) },
        ChatOption(S.ChatUndo.text, AuroraIcons.ChevronLeft) { ui.typing.cancel(); state.undo(); ui.focusAfterMenu() },
        ChatOption(S.ChatRedo.text, AuroraIcons.ChevronRight) { ui.typing.cancel(); state.redo(); ui.focusAfterMenu() },
    )
}
