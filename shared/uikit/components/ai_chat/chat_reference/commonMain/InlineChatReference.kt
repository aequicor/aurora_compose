package ru.aequicor.uikit.components.ai_chat

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.pointer.PointerIcon
import androidx.compose.ui.input.pointer.pointerHoverIcon
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import ru.aequicor.uikit.chat.ChatUi
import ru.aequicor.uikit.chat.MessageReference
import ru.aequicor.uikit.chat.ReferenceCard
import ru.aequicor.uikit.chat.isUserReference
import ru.aequicor.uikit.motion.quoteCaretBlink
import ru.aequicor.uikit.theme.Aurora

/**
 * The inline representation is measured as part of one line of the editable document.
 * The parent editor handles both hit zones in the same gesture as surrounding text.
 */
@Composable
internal fun InlineChatReference(
    reference: MessageReference,
    ui: ChatUi,
    selected: Boolean,
    onRemove: () -> Unit,
    gapAfter: Dp,
    start: Dp,
    end: Dp,
    height: Dp,
    quote: Int,
    caret: Int?,
) {
    Box(Modifier.fillMaxWidth().padding(bottom = gapAfter)) {
        // The selected object begins at the text origin. The smaller painted
        // card and its own pointer handlers start after the leading caret stop.
        val inline = Modifier.padding(end = end).testTag("quote-card").padding(start = start)
        ReferenceCard(reference, ui, inline, selected, onRemove)
        Box(Modifier.matchParentSize()) {
            Box(Modifier.width(start).fillMaxHeight().pointerHoverIcon(PointerIcon.Text).testTag("quote-before"))
            Box(Modifier.align(Alignment.CenterEnd).width(end).fillMaxHeight()
                .pointerHoverIcon(PointerIcon.Text).testTag("quote-after"))
            if (caret != null) {
                val before = caret == quote
                val x = if (before) 0.dp else start - end + 1.dp
                val alignment = if (before) Alignment.BottomStart else Alignment.BottomEnd
                val ink = if (ui.isUserReference(reference)) Aurora.colors.chatQuoteUserAccent
                    else Aurora.colors.chatQuoteReplyAccent
                Box(Modifier.align(alignment).offset(x = x).size(1.dp, height).testTag("quote-caret")
                    .quoteCaretBlink(caret).background(ink))
            }
        }
    }
}
