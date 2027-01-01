package ru.aequicor.uikit.chat

import androidx.compose.foundation.ScrollState
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.input.pointer.*
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.unit.dp
import ru.aequicor.uikit.primitives.markdown.*

/** Resolve against the glyph under the first press. A caret can reveal Markdown
 * syntax between clicks, moving the word away from the original coordinates. */
internal fun pointerWord(
    position: Offset,
    layout: TextLayoutResult,
    projection: MarkdownProjection,
): TextRange? {
    val glyph = layout.glyphIndex(position) ?: return null
    val word = layout.getWordBoundary(glyph)
    if (word.collapsed) return null
    val start = projection.transformedToOriginal(word.min)
    var end = projection.transformedToOriginal(word.max)
    // An ambiguous stop after the label of a link also maps to the end of its URL.
    // Double-click selects only the word, so replacing it keeps the destination.
    while (end > start && projection.originalToTransformed(end - 1) == word.max) end--
    return TextRange(start, end).takeUnless { it.collapsed }
}

internal fun pointerAction(
    position: Offset,
    layout: TextLayoutResult,
    projection: MarkdownProjection,
    document: MarkdownDocument,
    shortcut: Boolean,
): Decoration? {
    val glyph = layout.glyphIndex(position) ?: return null
    return document.decorations.firstOrNull { mark ->
        when {
            shortcut && mark.format == Format.Link -> glyph in
                projection.originalToTransformed(mark.content.min) until projection.originalToTransformed(mark.content.max)
            !shortcut && mark.format == Format.Task -> glyph == projection.originalToTransformed(mark.range.min) &&
                projection.rendered[glyph] in "☐☑"
            else -> false
        }
    }
}

private fun ChatUi.activate(mark: Decoration) {
    when (mark.format) {
        Format.Link -> {
            val url = mark.value
            if (url.isChatLink() &&
                url.none { it.isWhitespace() || it.isISOControl() }
            ) emit(ChatAction.OpenLink(url))
        }
        Format.Task -> {
            val draft = state.draft
            val at = mark.range.min + 1
            val next = if (draft.text[at] == ' ') "x" else " "
            state.editDraft(draft.copy(text = draft.text.replaceRange(at, at + 1, next)))
            focusInput()
        }
        else -> Unit
    }
}

private class ClickSeries {
    private var time = -1L
    private var point = Offset.Zero
    private var text = ""
    private var count = 0
    private var word: TextRange? = null
    private var first = 0

    fun clear() { count = 0 }

    fun press(view: QuoteLayout, down: PointerInputChange, scroll: Int, timeout: Long, slop: Float): TextRange? {
        val local = down.position - Offset(0f, scroll.toFloat())
        val repeated = count > 0 && text == view.source && down.uptimeMillis - time < timeout &&
            (local - point).getDistance() <= slop
        if (!repeated) {
            text = view.source
            word = view.wordAt(down.position)
            first = view.hit(down.position)
            count = 0
        }
        time = down.uptimeMillis
        point = local
        return when (++count) {
            1 -> null
            2 -> word
            else -> text.paragraphAt(first)
        }
    }

    fun extend(initial: TextRange, view: QuoteLayout, position: Offset): TextRange {
        val hit = view.hit(position)
        val target = when {
            count >= 3 -> view.source.paragraphAt(hit)
            else -> view.wordAt(position) ?: TextRange(hit)
        }
        val range = when {
            target.min < initial.min -> TextRange(initial.max, target.min)
            target.max > initial.max -> TextRange(initial.min, target.max)
            else -> return initial
        }
        return view.document.coverQuotedWords(range)
    }
}

/** Leave plain drafts, touch handles and the secondary button in Foundation.
 * A reference follows on a short click only. A drag starting there belongs to the field. */
internal suspend fun PointerInputScope.draftGestures(
    ui: ChatUi,
    scroll: ScrollState,
    layout: () -> QuoteLayout?,
    onWordClick: (Int, Long) -> Unit,
    pointer: (Offset?) -> Unit,
) {
    val clicks = ClickSeries()
    val state = ui.state
    fun select(range: TextRange) {
        val draft = state.draft
        if (range != draft.selection) state.editDraft(draft.copy(selection = range))
    }
    awaitEachGesture {
        val down = awaitFirstDown(requireUnconsumed = false, pass = PointerEventPass.Initial)
        val mouse = down.type == PointerType.Mouse
        if (mouse && !currentEvent.buttons.isPrimaryPressed) return@awaitEachGesture
        val initial = layout()?.takeIf { it.source == state.draft.text } ?: return@awaitEachGesture
        val quote = initial.quoteAt(down.position)
        val edge = quote != null && (down.position.x < initial.left || down.position.x >= initial.right)
        val keys = currentEvent.keyboardModifiers
        val shift = mouse && keys.isShiftPressed
        val shortcut = keys.isCtrlPressed || keys.isMetaPressed
        val slop = if (mouse) 2.dp.toPx() else viewConfiguration.touchSlop
        val action = if (mouse && !shift && quote == null && !keys.isAltPressed)
            initial.actionAt(down.position, shortcut) else null
        val multiple = if (mouse && !shift && !shortcut && action == null && quote == null)
            clicks.press(initial, down, scroll.value, viewConfiguration.doubleTapTimeoutMillis, slop)
        else { clicks.clear(); null }
        val anchor = if (shift) state.draft.selection.start else initial.hit(down.position)
        // Keep one click counter and one hit map across both sides of a
        // reference. A native second interpretation can select a word after
        // a completed drag, or remap a press after Markdown becomes visible.
        val textPress = mouse && quote == null && state.draft.quotes.isNotEmpty() &&
            !shortcut && !keys.isAltPressed && initial.document.blockAt(anchor) == null
        val owned = edge || shift || action != null || multiple != null || textPress
        if (owned) down.consume()
        if (multiple != null) {
            ui.focusInput()
            select(multiple)
        }
        pointer(down.position)
        var dragging = false
        try {
            while (true) {
                val event = awaitPointerEvent(PointerEventPass.Initial)
                val change = event.changes.singleOrNull { it.id == down.id } ?: break
                val view = layout()?.takeIf { it.source == initial.source && it.source == state.draft.text } ?: break
                pointer(change.position)
                if (!dragging && (change.position - down.position).getDistance() > slop) {
                    dragging = true
                    if (owned || mouse && quote != null) ui.focusInput()
                }
                if (dragging && (owned || mouse && quote != null)) {
                    change.consume()
                    val selection = if (multiple == null) TextRange(anchor, view.hit(change.position))
                        else clicks.extend(multiple, view, change.position)
                    select(selection)
                    // Scrolling follows the caret. At the first card its bottom-aligned
                    // caret can already be visible while the top is still clipped.
                    if (selection.end == 0 && scroll.value > 0 && change.position.y < scroll.value) {
                        scroll.dispatchRawDelta(-scroll.value.toFloat())
                    }
                } else if (!change.pressed && owned) {
                    change.consume()
                    if (action != null) {
                        if (change.uptimeMillis - down.uptimeMillis < viewConfiguration.longPressTimeoutMillis &&
                            view.actionAt(change.position, shortcut) == action
                        ) ui.activate(action)
                    } else if (multiple == null) {
                        ui.focusInput()
                        if (textPress && !shift && initial.hasHiddenMarkup(anchor)) {
                            onWordClick(anchor, viewConfiguration.doubleTapTimeoutMillis)
                        }
                        select(TextRange(anchor, initial.hit(down.position)))
                    }
                }
                if (!change.pressed) {
                    awaitPointerEvent(PointerEventPass.Final)
                    break
                }
            }
        } finally {
            if (dragging) clicks.clear()
            pointer(null)
        }
    }
}
