package ru.aequicor.uikit.components.ai_chat.items

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.text.BasicText
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.foundation.text.selection.SelectionState
import androidx.compose.material3.Icon
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.layout.onPlaced
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.*
import androidx.compose.ui.text.TextMeasurer
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.*
import kotlin.math.roundToInt
import ru.aequicor.uikit.chat.*
import ru.aequicor.uikit.components.ai_chat.*
import ru.aequicor.uikit.motion.*
import ru.aequicor.uikit.theme.Aurora

private val measurement = Regex("""\d+(?:[.,]\d+)? (?:dp|sp|px|[kmK]?B|ms)\b""")

// Leave the selectable string and its offsets intact. When a line ends
// between a number and its unit, give that line just less room than the
// number needs. Do not narrow the column below the width of the unit group.
private fun TextMeasurer.keepUnitsTogether(
    text: String, style: TextStyle, groups: List<IntRange>, width: Int, minimum: Int,
): Int {
    if (groups.isEmpty() || width <= minimum) return width
    var available = width
    for (range in groups) {
        val layout = measure(text, style, constraints = Constraints(maxWidth = available))
        val line = layout.getLineForOffset(range.first)
        if (line == layout.getLineForOffset(range.last)) continue
        val end = layout.getLineEnd(line, visibleEnd = true)
        if (end <= range.first || end > range.last) continue
        val lineText = text.substring(layout.getLineStart(line), end).trimEnd()
        val lineWidth = measure(lineText, style).size.width
        available = minOf(available, lineWidth - 1).coerceAtLeast(minimum)
    }
    return available
}

/** The label column and the event's hit target keep their origin throughout hover. */
@Composable
internal fun ToolLabels(
    event: ToolEvent, type: String, expanded: Boolean, show: Boolean, enabled: Boolean,
    selection: SelectionState, region: MessageRegion, style: TextStyle, operation: TextStyle,
    modifier: Modifier = Modifier,
) {
    val color = Aurora.colors
    val space = Aurora.spacing
    val meta = Aurora.typography.caption.copy(platformStyle = null)
    val status = event.status.label.text
    val labels = WorkStatus.entries.map { it.label.text }
    val measurer = rememberTextMeasurer()
    val longest = with(LocalDensity.current) {
        remember(labels, meta, measurer) { labels.maxOf { measurer.measure(it, meta, maxLines = 1).size.width } }.toDp()
    }
    val visible = show || event.status == WorkStatus.Failed
    val hover = toolHover(visible)
    val arrow = if (enabled) workArrow(expanded) else null
    val tint = when (event.status) {
        WorkStatus.Completed -> color.chatToolMarker
        WorkStatus.Failed -> color.danger
        else -> color.chatMetadata
    }
    val label = event.title
    val units = remember(label) { measurement.findAll(label).map { it.range }.toList() }
    val unitWidth = remember(measurer, label, units, style) {
        units.maxOfOrNull { measurer.measure(label.substring(it), style).size.width } ?: 0
    }
    val titleWidth = remember(measurer, label, style) { measurer.measure(label, style).size.width }
    Layout(modifier = modifier, content = {
        BasicText("$type ·", style = operation, maxLines = 1)
        SelectionContainer(state = selection) {
            BasicText(label, Modifier.onPlaced { region.textCoordinates = it },
                onTextLayout = { region.textLayout = it }, style = style)
        }
        Row(Modifier.graphicsLayer { alpha = hover.ink }
            .then(if (visible) Modifier.testTag("tool-status-${event.id}") else Modifier.clearAndSetSemantics { }),
            verticalAlignment = Alignment.CenterVertically) {
            BasicText(status, Modifier.weight(1f, fill = false).padding(start = space.small)
                .width(longest).wrapContentWidth(Alignment.End), style = meta.copy(color = tint))
            val slot = Modifier.padding(start = space.small).size(16.dp)
            if (arrow == null) Spacer(slot)
            else Icon(TranscriptIcons.Expand, null, slot.graphicsLayer { rotationZ = arrow.value }, tint = color.chatInk)
        }
    }) { children, constraints ->
        val width = if (constraints.hasBoundedWidth) constraints.maxWidth else
            constraints.constrainWidth(titleWidth + children[0].maxIntrinsicWidth(Constraints.Infinity) +
                longest.roundToPx() + (space.small * 3 + 19.dp).roundToPx())
        val gap = space.small.roundToPx()
        val minimum = maxOf(32.dp.roundToPx(), unitWidth.coerceAtMost(width / 2))
        val prefix = children[0].measure(Constraints())
        val controls = children[2].measure(Constraints(maxWidth = (width - minimum - gap).coerceAtLeast(0)))
        val prefixWidth = prefix.width + 3.dp.roundToPx()
        // At phone widths a hidden status and the operation label could leave
        // only three letters per line. The actual title takes priority.
        val readable = maxOf(minimum, titleWidth.coerceAtMost(96.dp.roundToPx()))
        val usePrefix = width >= prefixWidth + controls.width + gap + readable
        val start = if (usePrefix) prefixWidth else 0
        val available = width - start
        // For long names reserve the final line wraps before the controls appear.
        // This keeps the full text readable at narrow widths without changing row height.
        val minimumWidth = (available - controls.width - gap).coerceAtLeast(1)
        val reserve = if (titleWidth > minimumWidth) controls.width + gap
            else ((controls.width + gap) * hover.slot).roundToInt()
        val column = (available - reserve).coerceAtLeast(1)
        val textWidth = if (titleWidth > column) measurer.keepUnitsTogether(label, style, units, column, unitWidth)
            else column
        val title = children[1].measure(Constraints.fixedWidth(textWidth))
        val height = constraints.constrainHeight(maxOf(title.height, prefix.height, controls.height))
        // A wrapped title extends downwards. Its first line, the operation
        // and the controls remain beside the same timeline marker.
        val labelTop = (height - title.height) / 2
        val firstLine = region.textLayout?.getLineBottom(0)?.roundToInt() ?: title.height
        layout(width, height) {
            if (usePrefix) prefix.placeRelative(0, labelTop + (firstLine - prefix.height) / 2)
            title.placeRelative(start, labelTop)
            val controlsTop = labelTop + (firstLine - controls.height) / 2
            controls.placeRelative(width - controls.width, controlsTop.coerceIn(0, (height - controls.height).coerceAtLeast(0)))
        }
    }
}
