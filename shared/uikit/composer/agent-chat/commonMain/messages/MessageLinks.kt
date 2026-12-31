package ru.aequicor.uikit.chat

import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.input.pointer.*
import androidx.compose.ui.semantics.CustomAccessibilityAction
import androidx.compose.ui.semantics.customActions
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextLayoutResult
import ru.aequicor.uikit.primitives.markdown.Format
import ru.aequicor.uikit.primitives.markdown.MarkdownDocument
import ru.aequicor.uikit.primitives.markdown.MarkdownProjection
import ru.aequicor.uikit.theme.Aurora
import ru.aequicor.uikit.i18n.ai_chat.AuroraStrings as S

internal data class MessageLink(val start: Int, val end: Int, val label: String, val address: String)

internal fun messageLinks(document: MarkdownDocument, view: MarkdownProjection): List<MessageLink> =
    document.decorations.mapNotNull { mark ->
        if (mark.format != Format.Link) return@mapNotNull null
        val start = view.originalToTransformed(mark.content.min)
        val end = view.originalToTransformed(mark.content.max)
        if (start >= end) null else MessageLink(start, end, view.rendered.text.substring(start, end), mark.value)
    }

/** The closest caret stop can lie after a link even while the pointer is still
 * on its last glyph. Conversely, the blank part of a line is never a hit. */
internal fun TextLayoutResult.glyphIndex(point: Offset): Int? {
    val caret = getOffsetForPosition(point)
    return when {
        caret > 0 && getBoundingBox(caret - 1).contains(point) -> caret - 1
        caret < layoutInput.text.length && getBoundingBox(caret).contains(point) -> caret
        else -> null
    }
}

@Composable
internal fun Modifier.messageLinks(
    links: List<MessageLink>, layout: () -> TextLayoutResult?, open: (String) -> Unit,
): Modifier {
    val read by rememberUpdatedState(layout)
    val activate by rememberUpdatedState(open)
    var hovered by remember(links) { mutableStateOf<MessageLink?>(null) }
    val ink = Aurora.colors.surfaceInset
    val label = S.ChatOpen.text
    val pointer = pointerInput(links) {
        fun hit(point: Offset): MessageLink? {
            val i = read()?.glyphIndex(point) ?: return null
            return links.firstOrNull { i >= it.start && i < it.end }
        }
        awaitPointerEventScope {
            var down: PointerInputChange? = null
            var origin: MessageLink? = null
            while (true) {
                val event = awaitPointerEvent(PointerEventPass.Initial)
                val change = event.changes.firstOrNull() ?: continue
                if (change.type == PointerType.Mouse || change.type == PointerType.Stylus) {
                    when (event.type) {
                        PointerEventType.Exit -> hovered = null
                        PointerEventType.Enter, PointerEventType.Move -> hovered = hit(change.position)
                    }
                }
                when (event.type) {
                    PointerEventType.Press -> {
                        val primary = change.type != PointerType.Mouse || event.buttons.isPrimaryPressed
                        down = change.takeIf { primary && !change.isConsumed && event.changes.size == 1 }
                        origin = down?.let { hit(it.position) }
                    }
                    PointerEventType.Move -> if (down?.position != change.position) origin = null
                    PointerEventType.Exit -> origin = null
                    PointerEventType.Release -> {
                        val initial = down
                        val link = origin
                        down = null
                        origin = null
                        if (link != null && initial != null && initial.id == change.id &&
                            initial.position == change.position && !change.isConsumed &&
                            change.uptimeMillis - initial.uptimeMillis < viewConfiguration.longPressTimeoutMillis &&
                            hit(change.position) == link
                        ) activate(link.address)
                    }
                }
            }
        }
    }.semantics {
        customActions = links.map { link ->
            CustomAccessibilityAction("$label ${link.label}") { activate(link.address); true }
        }
    }
    val current = hovered ?: return pointer
    // Draw behind existing glyphs. Replacing an AnnotatedString on hover loses a live drag.
    return pointer.pointerHoverIcon(PointerIcon.Hand).drawBehind {
        val text = read() ?: return@drawBehind
        if (current.end <= text.layoutInput.text.length) {
            drawPath(text.getPathForRange(current.start, current.end), ink)
        }
    }
}
