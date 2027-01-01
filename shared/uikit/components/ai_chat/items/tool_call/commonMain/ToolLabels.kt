package ru.aequicor.uikit.components.ai_chat.items

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.text.BasicText
import androidx.compose.foundation.text.selection.DisableSelection
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.foundation.text.selection.SelectionState
import androidx.compose.material3.Icon
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Paint
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.layout.layout
import androidx.compose.ui.layout.onPlaced
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.*
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.*
import kotlin.math.roundToInt
import ru.aequicor.uikit.chat.*
import ru.aequicor.uikit.components.ai_chat.*
import ru.aequicor.uikit.motion.*
import ru.aequicor.uikit.theme.Aurora
import ru.aequicor.uikit.theme.LocalWorkTextStyle

// Measure the title once at its natural width. On hover only its viewport narrows,
// preserving selection offsets and the origin of the first glyph.
internal fun Modifier.fadeOverflow(region: MessageRegion): Modifier = clipToBounds().drawWithCache {
    val mask = Brush.horizontalGradient(
        listOf(Color.Black, Color.Transparent),
        startX = size.width - minOf(32.dp.toPx(), size.width / 2f),
        endX = size.width,
    )
    val bounds = Rect(0f, 0f, size.width, size.height)
    val paint = Paint()
    onDrawWithContent {
        if (size.width > 0f && (region.textLayout?.size?.width ?: 0) > size.width) {
            val canvas = drawContext.canvas
            canvas.saveLayer(bounds, paint)
            try {
                drawContent()
                drawRect(mask, blendMode = BlendMode.DstIn)
            } finally {
                canvas.restore()
            }
        } else drawContent()
    }
}.layout { measurable, constraints ->
    // Short labels own the full available line (including its selection hit
    // area). A longer label keeps its natural width behind the fading edge.
    val text = measurable.measure(constraints.copy(maxWidth = Constraints.Infinity))
    layout(constraints.constrainWidth(text.width), text.height) { text.placeRelative(0, 0) }
}

/** The label column and the event's hit target keep their origin throughout hover. */
@Composable
internal fun ToolLabels(
    event: ToolEvent, label: String, type: String?, expanded: Boolean, show: Boolean, enabled: Boolean,
    selection: SelectionState, region: MessageRegion, style: TextStyle, operation: TextStyle,
    modifier: Modifier = Modifier,
) {
    val color = Aurora.colors
    val space = Aurora.spacing
    val meta = Aurora.typography.caption.copy(platformStyle = LocalWorkTextStyle.current)
    val status = event.status.label.text
    val labels = WorkStatus.entries.map { it.label.text }
    val measurer = rememberTextMeasurer()
    val longest = with(LocalDensity.current) {
        remember(labels, meta, measurer) { labels.maxOf { measurer.measure(it, meta, maxLines = 1).size.width } }.toDp()
    }
    val hover = toolHover(show)
    val arrow = if (enabled) workArrow(expanded) else null
    val tint = when (event.status) {
        WorkStatus.Completed -> color.chatToolMarker
        WorkStatus.Failed -> color.danger
        else -> color.chatMetadata
    }
    Layout(modifier = modifier, content = {
        if (type != null) BasicText("$type ·", style = operation, maxLines = 1)
        else Spacer(Modifier.size(0.dp))
        val title: @Composable () -> Unit = {
            BasicText(label, Modifier.fillMaxWidth().fadeOverflow(region).onPlaced { region.textCoordinates = it },
                onTextLayout = { region.textLayout = it }, style = style, maxLines = 1, softWrap = false)
        }
        if (event.kind == ToolKind.Execute) DisableSelection(content = title)
        else SelectionContainer(state = selection, content = title)
        Row(Modifier.graphicsLayer { alpha = hover.ink }
            .then(if (show) Modifier.testTag("tool-status-${event.id}") else Modifier.clearAndSetSemantics { }),
            verticalAlignment = Alignment.CenterVertically) {
            BasicText(status, Modifier.weight(1f, fill = false).padding(start = space.small)
                .width(longest).wrapContentWidth(Alignment.End), style = meta.copy(color = tint), maxLines = 1, softWrap = false)
            val slot = Modifier.padding(start = space.small).size(16.dp)
            if (arrow == null) Spacer(slot)
            else Icon(TranscriptIcons.Expand, null, slot.graphicsLayer { rotationZ = arrow.value }, tint = color.chatInk)
        }
    }) { children, constraints ->
        val gap = space.small.roundToPx()
        val prefix = children[0].measure(Constraints())
        val prefixWidth = if (type == null) 0 else prefix.width + 3.dp.roundToPx()
        val width = if (constraints.hasBoundedWidth) constraints.maxWidth else
            constraints.constrainWidth(prefixWidth + children[1].maxIntrinsicWidth(Constraints.Infinity) +
                longest.roundToPx() + 3 * gap + 16.dp.roundToPx())
        val controls = children[2].measure(Constraints(maxWidth = (width - 32.dp.roundToPx() - gap).coerceAtLeast(0)))
        // The prefix decision is independent of hover progress. Keep room for a
        // readable title even when the longest localized status is visible.
        val usePrefix = type != null && width >= prefixWidth + controls.width + gap + 96.dp.roundToPx()
        val start = if (usePrefix) prefixWidth else 0
        val reserve = ((controls.width + gap) * hover.slot).roundToInt()
        val title = children[1].measure(Constraints.fixedWidth((width - start - reserve).coerceAtLeast(0)))
        val height = constraints.constrainHeight(maxOf(title.height, prefix.height, controls.height))
        layout(width, height) {
            if (usePrefix) prefix.placeRelative(0, (height - prefix.height) / 2)
            title.placeRelative(start, (height - title.height) / 2)
            controls.placeRelative(width - controls.width, (height - controls.height) / 2)
        }
    }
}
