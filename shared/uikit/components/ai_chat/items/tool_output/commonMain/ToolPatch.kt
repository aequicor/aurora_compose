package ru.aequicor.uikit.components.ai_chat.items

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.BasicText
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.foundation.text.selection.SelectionState
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.layout.onPlaced
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import ru.aequicor.uikit.chat.*
import ru.aequicor.uikit.components.ai_chat.codePreview
import ru.aequicor.uikit.theme.Aurora

/** The gutters are outside the selectable text. Copying a patch never adds line numbers. */
@Composable
internal fun ToolPatch(
    block: ToolContent.Diff, fragment: String, target: MessageTarget,
    selection: SelectionState, region: MessageRegion,
) {
    val colors = Aurora.colors
    val type = Aurora.typography
    val lines = remember(block.changes, target.offset, fragment) { block.changes.lines(fragment, target.offset) }
    val style = type.caption.copy(fontFamily = type.code.fontFamily, lineHeight = type.label.lineHeight)
    val display = codePreview(fragment, "diff", rowBackground = true)
    var layout by remember(display) { mutableStateOf<TextLayoutResult?>(null) }
    Row(Modifier.fillMaxWidth().drawBehind {
        val height = size.height / lines.size.coerceAtLeast(1)
        val stripe = 2.dp.toPx()
        lines.forEachIndexed { index, line ->
            val added = line.sign == '+'
            if (added || line.sign == '-') {
                val origin = Offset(0f, index * height)
                drawRect(if (added) colors.diffAddedSurface else colors.diffRemovedSurface,
                    origin, Size(size.width, height))
                drawRect(if (added) colors.diffAdded else colors.diffRemoved,
                    origin, Size(stripe, height))
            }
        }
    }) {
        if (lines.any { it.old != null || it.new != null }) {
            val digits = maxOf(3, lines.maxOf { maxOf(it.old ?: 0, it.new ?: 0) }.toString().length)
            val gutter = style.copy(color = colors.chatMetadata, textAlign = TextAlign.End)
            for (old in listOf(true, false)) {
                BasicText(lines.joinToString("\n") {
                    (if (old) it.old else it.new)?.toString().orEmpty().padStart(digits)
                }, Modifier.widthIn(min = 36.dp).padding(horizontal = 4.dp),
                    softWrap = false, style = gutter)
            }
        }
        SelectionContainer(modifier = Modifier.weight(1f), state = selection) {
            BasicText(display, Modifier.padding(start = Aurora.spacing.small)
                .testTag("chat-code-body").horizontalScroll(rememberScrollState())
                .onPlaced { region.textCoordinates = it }
                .drawBehind {
                    val text = layout ?: return@drawBehind
                    val height = style.fontSize.toPx() * (14f / 12f)
                    val radius = CornerRadius(style.fontSize.toPx() * .2f)
                    for (line in lines) {
                        val tint = if (line.sign == '+') colors.diffAddedHighlight else colors.diffRemovedHighlight
                        for (span in line.emphasis) {
                            val bounds = text.getPathForRange(span.first, span.last + 1).getBounds()
                            drawRoundRect(tint, Offset(bounds.left, bounds.center.y - height / 2),
                                Size(bounds.width, height), radius)
                        }
                    }
                }, softWrap = false,
                style = style.copy(color = colors.textPrimary), onTextLayout = {
                    layout = it
                    region.textLayout = it
                })
        }
    }
}
