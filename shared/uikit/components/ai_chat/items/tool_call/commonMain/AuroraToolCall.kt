package ru.aequicor.uikit.components.ai_chat.items

import androidx.compose.foundation.hoverable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsHoveredAsState
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.text.BasicText
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.foundation.text.selection.rememberSelectionState
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.layout
import androidx.compose.ui.layout.onPlaced
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.*
import androidx.compose.ui.text.*
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.*
import kotlin.math.roundToInt
import ru.aequicor.getPlatform
import ru.aequicor.uikit.chat.*
import ru.aequicor.uikit.components.ai_chat.*
import ru.aequicor.uikit.icons.AuroraIcons
import ru.aequicor.uikit.motion.WorkArrival
import ru.aequicor.uikit.motion.eventInk
import ru.aequicor.uikit.motion.rememberDisclosureTarget
import ru.aequicor.uikit.motion.stageHoverAlpha
import ru.aequicor.uikit.motion.workArrow
import ru.aequicor.uikit.motion.streamShimmer
import ru.aequicor.uikit.motion.smoothContentSize
import ru.aequicor.uikit.primitives.rememberFocusVisibility
import ru.aequicor.uikit.theme.Aurora
import ru.aequicor.uikit.tokens.AuroraStrings as S

/** The clickable title of a call. Its output belongs to the caller. */
@Composable
fun AuroraToolCall(
    event: ToolEvent,
    expanded: Boolean,
    onExpandedChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
) {
    val interaction = remember(event.id) { MutableInteractionSource() }
    val anchor = rememberDisclosureTarget()
    ToolCallItem(
        event, expanded, enabled, interaction,
        MessageTarget(MessagePart.Tool, eventId = event.id), fold = null,
        before = false, after = false, inset = if (getPlatform().usesTouchLayout) 40.dp else 18.dp,
        entrance = null, next = null, thought = null, modifier = modifier.smoothContentSize().then(anchor.modifier),
    ) {
        anchor.hold()
        onExpandedChange(!expanded)
    }
}

internal fun ToolKind.callAppearance() = when (this) {
    ToolKind.File -> TranscriptIcons.Read to S.ChatToolFile
    ToolKind.Read -> TranscriptIcons.Read to S.ChatToolRead
    ToolKind.Edit -> ChatIcons.Edit to S.ChatToolEdit
    ToolKind.Delete -> AuroraIcons.Close to S.ChatToolDelete
    ToolKind.Move -> ChatIcons.Folder to S.ChatToolMove
    ToolKind.Search -> TranscriptIcons.Search to S.ChatToolSearch
    ToolKind.Reasoning -> TranscriptIcons.Think to S.ChatToolReason
    ToolKind.Command -> AuroraIcons.Code to S.ChatToolCommand
    ToolKind.Call -> AuroraIcons.Search to S.ChatTool
}

@Composable
internal fun ToolCallItem(
    event: ToolEvent, open: Boolean, enabled: Boolean, interaction: MutableInteractionSource,
    callTarget: MessageTarget, fold: ChatOption?, before: Boolean, after: Boolean, inset: Dp,
    entrance: WorkArrival?, next: WorkArrival?, thought: State<Float>?, modifier: Modifier,
    toggle: () -> Unit,
) {
    val colors = Aurora.colors
    val space = Aurora.spacing
    val status = event.status.label.text
    val disclosure = if (open) S.Expanded.text else S.Collapsed.text
    val (icon, type) = event.tool.callAppearance()
    val reasoning = event.tool == ToolKind.Reasoning
    val style = Aurora.typography.label.copy(color = colors.chatInk, fontWeight = FontWeight.Normal, platformStyle = null)
    val operation = Aurora.typography.bodySmall.copy(color = colors.chatMetadata, platformStyle = null)
    val callRegion = rememberMessageRegion(callTarget)
    val titleSelection = key(event.id) { rememberSelectionState() }
    val touch = getPlatform().usesTouchLayout
    val markerInset = with(LocalDensity.current) { if (touch || reasoning) 0f else 12.dp.toPx() }
    val alignment = remember(callRegion, markerInset) { ToolAlignment(callRegion, markerInset) }
    val focus = rememberFocusVisibility()
    val hovered by interaction.collectIsHoveredAsState()
    val show = touch || hovered || focus.visible
    val hit = if (enabled) {
        focus.observer.selectableDisclosure(Aurora.shapes.small, interaction, titleSelection, toggle)
    } else {
        Modifier.hoverable(interaction).semantics { disabled() }
    }
    Row(
        modifier.fillMaxWidth().testTag("tool-${event.id}")
            .messageRegion(callRegion, event.command ?: event.title, titleSelection, fold,
                format = if (event.command == null) OutputKind.Text else OutputKind.Code)
            .semantics { stateDescription = if (enabled) "$status · $disclosure" else status }
            .workMarker(event.status, true, before, after,
                titleCenter = alignment::center, entrance = entrance, next = next)
            .eventInk(entrance)
            .then(hit).padding(start = inset, end = space.small)
            .heightIn(min = when {
                touch -> 48.dp
                thought != null -> 0.dp
                else -> 24.dp
            }),
        verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(space.small),
    ) {
        Icon(icon, null, Modifier.align(alignment).toolOutline(event.tool).size(16.dp), tint = colors.chatInk)
        if (!reasoning) {
            ToolLabels(event, type.text, open, show, enabled, titleSelection, callRegion, style, operation, Modifier.weight(1f))
        } else {
            val streaming = thought != null && event.status == WorkStatus.Running
            val shimmer = if (streaming) Modifier.testTag("stream-status")
                .semantics { liveRegion = LiveRegionMode.Polite }
                .streamShimmer(colors.chatMetadata, colors.chatInk) else Modifier
            SelectionContainer(
                state = titleSelection,
                modifier = Modifier.weight(1f).wrapContentWidth(Alignment.Start),
            ) {
                BasicText(event.title, shimmer.onPlaced { callRegion.textCoordinates = it },
                    onTextLayout = { callRegion.textLayout = it }, style = style)
            }
            if (event.status == WorkStatus.Failed) {
                Text(status, Modifier.align(alignment), color = colors.danger, style = Aurora.typography.caption)
            }
            if (enabled) {
                val opacity = stageHoverAlpha(show)
                val angle = workArrow(open, thought)
                Icon(TranscriptIcons.Expand, null, Modifier.align(alignment).size(16.dp)
                    .graphicsLayer { alpha = opacity.value; rotationZ = angle.value }, tint = colors.chatInk)
            } else Spacer(Modifier.size(16.dp))
        }
    }
}

// Use the measured first line for touch targets, scaled fonts and wrapped calls.
// Row places its children after the title has reported its layout.
private class ToolAlignment(private val region: MessageRegion, private val minimum: Float) : Alignment.Vertical {
    fun center(height: Int): Float {
        val text = region.textLayout?.takeIf { it.lineCount > 1 } ?: return height / 2f
        return maxOf(minimum, (height - text.size.height) / 2f + text.getLineBottom(0) / 2f)
    }

    override fun align(size: Int, space: Int): Int =
        (center(space) - size / 2f).roundToInt().coerceAtLeast(0)
}

// Match the visible outline (not the 24-unit viewport) of the reference glyphs.
private fun Modifier.toolOutline(kind: ToolKind): Modifier = layout { measurable, constraints ->
    val inset = when (kind) {
        ToolKind.Search -> 2f / 24
        ToolKind.Read, ToolKind.File -> 3f / 24
        ToolKind.Reasoning -> 1f / 24
        else -> 0f
    }
    val item = measurable.measure(constraints)
    val width = constraints.constrainWidth(14.dp.roundToPx())
    val scale = minOf(1f, width / ((1 - 2 * inset) * item.width).coerceAtLeast(1f))
    layout(width, item.height) {
        item.placeWithLayer(0, 0) {
            transformOrigin = TransformOrigin(0f, .5f)
            scaleX = scale
            scaleY = scale
            translationX = -inset * item.width * scale
        }
    }
}
