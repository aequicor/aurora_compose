package ru.aequicor.uikit.chat

import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.ClipOp
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.input.key.*
import androidx.compose.ui.input.pointer.*
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import ru.aequicor.uikit.motion.quoteCaretBlink
import ru.aequicor.uikit.primitives.markdown.*
import ru.aequicor.uikit.theme.Aurora

/** The two sides of a card are real, consecutive UTF-16 offsets in the same field. */
internal fun String.quoteAt(offset: Int): Int? = when {
    getOrNull(offset) == QuoteMarker -> offset
    getOrNull(offset - 1) == QuoteMarker -> offset - 1
    else -> null
}

/** Text coordinates are relative to the scrolling document, including during a drag. */
internal class QuoteLayout(
    val source: String,
    private val projection: MarkdownProjection,
    private val layout: TextLayoutResult,
    blocks: List<DocumentBlock>,
    val left: Int,
    val right: Int,
    private val inset: Int,
    private val caretHeight: Int,
) {
    private fun lineAt(offset: Int) = layout.getLineForOffset(projection.originalToTransformed(offset))
    private val quotes = blocks.filter { it.kind == BlockKind.Reference }.associate {
        lineAt(it.range.min) to it.range.min
    }

    fun markerRows(width: Float): Path = Path().apply {
        for (line in quotes.keys) {
            addRect(Rect(0f, layout.getLineTop(line), width, layout.getLineBottom(line)))
        }
    }

    fun cursor(offset: Int): Rect {
        val quote = source.quoteAt(offset) ?: return layout.getCursorRect(projection.originalToTransformed(offset))
        val bottom = layout.getLineBottom(lineAt(quote)) - inset
        val x = if (offset == quote) 0f else (right + left).toFloat()
        return Rect(x, bottom - caretHeight, x, bottom)
    }

    fun quoteAt(position: Offset): Int? = quotes[layout.getLineForVerticalPosition(position.y)]

    fun hit(position: Offset): Int {
        val line = layout.getLineForVerticalPosition(position.y)
        quotes[line]?.let { return if (position.x < layout.size.width / 2f) it else it + 1 }
        val raw = projection.transformedToOriginal(layout.getOffsetForPosition(position))
        // Clicking beyond the end of a line can land after the zero-width newline
        // anchor, on the next paragraph. Prefer the stop on the actual clicked line.
        val quote = source.quoteAt(raw) ?: return raw
        return if (line < lineAt(quote)) quote - source.breakBefore(quote)
        else quote + 1 + source.breakAt(quote + 1)
    }

    fun vertical(offset: Int, step: Int, column: Float): Int {
        val current = source.quoteAt(offset)
        val line = lineAt(current ?: offset) + step
        if (line !in 0 until layout.lineCount) {
            return if (step < 0) 0 else source.length
        }
        val next = quotes[line]
        return when {
            next != null -> {
                // Enter from above on the left and from below on the right. Between
                // adjacent cards preserve the edge, independent of their heights.
                val after = if (current == null) step < 0 else offset > current
                if (after) next + 1 else next
            }
            current != null && step < 0 -> current - source.breakBefore(current)
            current != null -> current + 1 + source.breakAt(current + 1)
            else -> hit(Offset(column, (layout.getLineTop(line) + layout.getLineBottom(line)) / 2f))
        }
    }
}

/** View-local navigation state. Content, selection and undo history belong to the host. */
internal class QuoteEditing(private val ui: ChatUi) {
    private val state get() = ui.state
    var layout by mutableStateOf<QuoteLayout?>(null)
    private var column: Float? = null
    private var pointer: Offset? = null

    // The reference already paints its selected fill. Exclude the native selection
    // rectangle behind it so the insets and rounded corners stay transparent.
    fun selectionMask() = Modifier.drawWithCache {
        val rows = layout?.markerRows(size.width)
        onDrawWithContent {
            if (rows == null) drawContent()
            else clipPath(rows, ClipOp.Difference) { this@onDrawWithContent.drawContent() }
        }
    }

    fun fieldEdit(next: TextRange, previous: TextRange): TextRange {
        column = null
        val p = pointer ?: return next
        val view = layout?.takeIf { it.source == state.draft.text } ?: return next
        if (view.source.quoteAt(next.end) == null) return next
        val hit = view.hit(p)
        return if (next.collapsed) TextRange(hit)
        else TextRange(if (previous.collapsed) previous.end else next.start, hit)
    }

    private fun select(range: TextRange) {
        state.editDraft(state.draft.copy(selection = range))
    }

    fun key(event: KeyEvent): Boolean {
        val draft = state.draft
        if (draft.quotes.isEmpty() || event.isCtrlPressed || event.isMetaPressed || event.isAltPressed) return false
        val text = draft.text
        val selection = draft.selection
        val offset = selection.end
        val current = text.quoteAt(offset)
        val extend = event.isShiftPressed
        val step = when (event.key) {
            Key.DirectionUp, Key.DirectionLeft, Key.Backspace, Key.MoveHome -> -1
            else -> 1
        }
        val target = when (event.key) {
            Key.DirectionUp, Key.DirectionDown -> {
                val view = layout?.takeIf { it.source == text } ?: return false
                val x = column ?: view.cursor(offset).left
                val position = view.vertical(offset, step, x)
                column = x.takeIf { current == null && text.quoteAt(position) == null }
                position
            }
            Key.MoveHome, Key.MoveEnd -> {
                if (current == null) return false
                if (step < 0) current else current + 1
            }
            Key.DirectionLeft, Key.DirectionRight, Key.Backspace, Key.Delete, Key.NumPadDelete -> {
                column = null
                val deleting = event.key != Key.DirectionLeft && event.key != Key.DirectionRight
                val neighbour = if (step < 0) offset - 1 else offset
                val crossing = text.getOrNull(neighbour) == QuoteMarker
                val distance = if (step < 0) text.breakBefore(offset) else text.breakAt(offset)
                val across = offset + step * distance
                val boundary = distance > 0 && (current != null || text.quoteAt(across) != null)
                when {
                    deleting -> {
                        val range = when {
                            !selection.collapsed -> selection
                            crossing -> TextRange(offset, offset + step)
                            boundary -> TextRange(offset, across)
                            else -> return false
                        }
                        state.editDraft(draft.replace(range, ""))
                        return true
                    }
                    !extend && !selection.collapsed -> if (step < 0) selection.min else selection.max
                    crossing -> offset + step
                    boundary -> across
                    else -> return false
                }
            }
            else -> return false
        }
        select(TextRange(if (extend) selection.start else target, target))
        return true
    }

    /** Native field selection handles gestures starting in text. A press starting on the
     * overlay needs the same hit testing without stealing a short click from its actions. */
    fun gestures(): Modifier = Modifier.pointerInput(this) {
        awaitEachGesture {
            val down = awaitFirstDown(requireUnconsumed = false, pass = PointerEventPass.Initial)
            val initial = layout?.takeIf { it.source == state.draft.text } ?: return@awaitEachGesture
            val quote = initial.quoteAt(down.position)
            val edge = quote != null && (down.position.x < initial.left || down.position.x >= initial.right)
            val mouse = down.type == PointerType.Mouse
            val shift = currentEvent.keyboardModifiers.isShiftPressed
            val anchor = if (shift) state.draft.selection.start else initial.hit(down.position)
            val slop = if (mouse) 2f else viewConfiguration.touchSlop
            var dragging = false
            column = null
            pointer = down.position
            if (edge) down.consume()
            try {
                while (true) {
                    val event = awaitPointerEvent(PointerEventPass.Initial)
                    val change = event.changes.firstOrNull { it.id == down.id } ?: break
                    val view = layout?.takeIf { it.source == initial.source && it.source == state.draft.text } ?: break
                    pointer = change.position
                    if (quote != null && (mouse || edge)) {
                        if (!dragging && (change.position - down.position).getDistance() > slop) {
                            dragging = true
                            ui.focusInput()
                        }
                        if (dragging) {
                            change.consume()
                            select(TextRange(anchor, view.hit(change.position)))
                        } else if (!change.pressed && (edge || shift)) {
                            change.consume()
                            ui.focusInput()
                            select(TextRange(anchor, initial.hit(down.position)))
                        }
                    }
                    if (!change.pressed) {
                        awaitPointerEvent(PointerEventPass.Final)
                        break
                    }
                }
            } finally {
                pointer = null
            }
        }
    }
}

@Composable
internal fun QuoteRow(
    start: Dp,
    end: Dp,
    height: Dp,
    quote: Int,
    caret: Int?,
    content: @Composable () -> Unit,
) {
    Box(Modifier.fillMaxWidth()) {
        Box(Modifier.padding(start = start, end = end)) { content() }
        Box(Modifier.matchParentSize()) {
            Box(Modifier.width(start).fillMaxHeight().pointerHoverIcon(PointerIcon.Text).testTag("quote-before"))
            Box(Modifier.align(Alignment.CenterEnd).width(end).fillMaxHeight()
                .pointerHoverIcon(PointerIcon.Text).testTag("quote-after"))
            if (caret != null) {
                val x = if (caret == quote) 0.dp else start - end + 2.dp
                val alignment = if (caret == quote) Alignment.BottomStart else Alignment.BottomEnd
                Box(Modifier.align(alignment).offset(x = x).size(2.dp, height).testTag("quote-caret")
                    .quoteCaretBlink(caret).background(Aurora.colors.textPrimary))
            }
        }
    }
}
