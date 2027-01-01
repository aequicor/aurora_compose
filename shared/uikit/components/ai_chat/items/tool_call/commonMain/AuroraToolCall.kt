package ru.aequicor.uikit.components.ai_chat.items

import androidx.compose.foundation.hoverable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsHoveredAsState
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.text.BasicText
import androidx.compose.foundation.text.selection.DisableSelection
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.foundation.text.selection.rememberSelectionState
import androidx.compose.material3.Icon
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.layout
import androidx.compose.ui.layout.onPlaced
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.*
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.*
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
import ru.aequicor.uikit.theme.LocalWorkTextStyle
import ru.aequicor.uikit.i18n.ai_chat.AuroraStrings as S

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
        if (event.kind == ToolKind.Think) event.copy(title = S.ChatToolReason.text) else event,
        expanded, enabled, interaction,
        MessageTarget(MessagePart.Tool, eventId = event.id), fold = null,
        before = false, after = false, inset = if (getPlatform().usesTouchLayout) 40.dp else 18.dp,
        entrance = null, next = null, thought = null, modifier = modifier.smoothContentSize().then(anchor.modifier),
    ) {
        anchor.hold()
        onExpandedChange(!expanded)
    }
}

internal fun ToolKind.callAppearance() = when (this) {
    ToolKind.Read -> AuroraIcons.FileText to S.ChatToolRead
    ToolKind.Edit -> AuroraIcons.FilePenLine to S.ChatToolEdit
    ToolKind.Delete -> AuroraIcons.Trash2 to S.ChatToolDelete
    ToolKind.Move -> AuroraIcons.FolderInput to S.ChatToolMove
    ToolKind.Search -> AuroraIcons.SearchOutline to S.ChatToolSearch
    ToolKind.Execute -> AuroraIcons.Terminal to S.ChatToolCommand
    ToolKind.Think -> AuroraIcons.Brain to S.ChatToolReason
    ToolKind.Fetch -> AuroraIcons.Globe to S.ChatToolFetch
    ToolKind.SwitchMode -> AuroraIcons.ArrowLeftRight to S.ChatToolSwitchMode
    ToolKind.Other -> AuroraIcons.Wrench to S.ChatTool
}

private fun ToolEvent.fileName(): String? {
    if (kind != ToolKind.Read && kind != ToolKind.Edit && kind != ToolKind.Delete && kind != ToolKind.Move) return null
    return content.firstNotNullOfOrNull { block ->
        val path = when (block) {
            is ToolContent.Diff -> block.path
            is ToolContent.Image -> block.file.name
            is ToolContent.File -> block.file.name
            else -> null
        }
        path?.trimEnd('/', '\\')?.substringAfterLast('/')?.substringAfterLast('\\')?.takeIf { it.isNotBlank() }
    }
}

// Keep a caller's title (including the full path) intact. The command is the only
// case where a structured value takes precedence over a human-written title.
private fun ToolEvent.heading(type: String, command: String?): String {
    command?.lineSequence()?.firstOrNull { it.isNotBlank() }?.let { return it }
    val supplied = title.lineSequence().firstOrNull { it.isNotBlank() }
    if (kind == ToolKind.Think) return supplied ?: type
    val single = supplied?.compactOperation(type, kind)
    if (single != null && single != type) return single
    return fileName() ?: type
}

@Composable
internal fun ToolCallItem(
    event: ToolEvent, open: Boolean, enabled: Boolean, interaction: MutableInteractionSource,
    callTarget: MessageTarget, fold: ChatOption?, before: Boolean, after: Boolean, inset: Dp,
    entrance: WorkArrival?, next: WorkArrival?, thought: State<Float>?, modifier: Modifier,
    standalone: Boolean = false, toggle: () -> Unit,
) {
    val colors = Aurora.colors
    val space = Aurora.spacing
    val status = event.status.label.text
    val disclosure = if (open) S.Expanded.text else S.Collapsed.text
    val (icon, type) = event.kind.callAppearance()
    val reasoning = event.kind == ToolKind.Think
    val style = Aurora.typography.label.copy(color = colors.chatInk, fontWeight = FontWeight.Normal, platformStyle = LocalWorkTextStyle.current)
    val operation = Aurora.typography.bodySmall.copy(color = colors.chatMetadata, platformStyle = LocalWorkTextStyle.current)
    val callRegion = rememberMessageRegion(callTarget)
    val titleSelection = if (enabled || event.kind == ToolKind.Execute) null else key(event.id) { rememberSelectionState() }
    val touch = getPlatform().usesTouchLayout
    val command = if (event.kind == ToolKind.Execute) {
        event.content.firstNotNullOfOrNull { (it as? ToolContent.Console)?.command?.takeIf(String::isNotBlank) }
    } else null
    val operationName = type.text
    val title = event.heading(operationName, command)
    val prefix = remember(title, operationName, event.kind) {
        operationName.takeUnless { reasoning || title.includesOperation(it, event.kind) }
    }
    val focus = rememberFocusVisibility()
    val hovered by interaction.collectIsHoveredAsState()
    val show = touch || hovered || focus.visible
    val hit = if (enabled) {
        focus.observer.selectableDisclosure(Aurora.shapes.small, interaction, toggle = toggle)
    } else {
        Modifier.hoverable(interaction).semantics { disabled() }
    }
    Row(
        modifier.fillMaxWidth().testTag("tool-${event.id}")
            .messageRegion(callRegion, command ?: event.title.ifBlank { title }, titleSelection, fold,
                format = if (command == null) OutputKind.Text else OutputKind.Code)
            .semantics { stateDescription = if (enabled) "$status · $disclosure" else status }
            .workMarker(event.status, if (standalone) WorkMarker.Standalone else WorkMarker.Call,
                before, after, entrance, next, titleCenter = { it / 2f })
            .eventInk(entrance)
            .then(hit).padding(start = inset, end = space.small)
            .heightIn(min = when {
                touch -> 48.dp
                thought != null -> 0.dp
                else -> 24.dp
            }),
        verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(space.small),
    ) {
        // Timeline alignment may change, but the category always uses its catalog icon.
        val timeline = !callTarget.stepId.isNullOrEmpty()
        when {
            reasoning && thought != null ->
                Icon(icon, null, Modifier.timelineGlyph(1f / 24f).size(16.dp), tint = colors.chatInk)
            timeline && event.kind == ToolKind.Other ->
                Icon(icon, null, Modifier.clipToBounds().timelineGlyph(2f / 24f).size(16.dp), tint = colors.chatInk)
            timeline && event.kind == ToolKind.Execute ->
                Icon(icon, null, Modifier.timelineGlyph(1f / 16f).size(16.dp), tint = colors.chatInk)
            else -> Icon(icon, null, Modifier.width(14.dp).clipToBounds()
                .wrapContentWidth(Alignment.CenterHorizontally, unbounded = true).size(16.dp), tint = colors.chatInk)
        }
        if (!reasoning) {
            ToolLabels(event, title, prefix, open, show, enabled, titleSelection, callRegion, style, operation, Modifier.weight(1f))
        } else {
            val streaming = thought != null && event.status == WorkStatus.Running
            val shimmer = if (streaming) Modifier.testTag("stream-status")
                .semantics { liveRegion = LiveRegionMode.Polite }
                .streamShimmer(colors.chatMetadata, colors.chatInk) else Modifier
            Box(Modifier.weight(1f).wrapContentWidth(Alignment.Start)) {
                val label: @Composable () -> Unit = {
                    BasicText(title, shimmer.fadeOverflow(callRegion).onPlaced { callRegion.textCoordinates = it },
                        onTextLayout = { callRegion.textLayout = it }, style = style, maxLines = 1, softWrap = false)
                }
                if (titleSelection == null) DisableSelection(content = label)
                else SelectionContainer(state = titleSelection, content = label)
            }
            if (enabled) {
                val opacity = stageHoverAlpha(show)
                val angle = workArrow(open, thought)
                Icon(TranscriptIcons.Expand, null, Modifier.size(16.dp)
                    .graphicsLayer { alpha = opacity.value; rotationZ = angle.value }, tint = colors.chatInk)
            } else Spacer(Modifier.size(16.dp))
        }
    }
}

/** Align the stroke, excluding the transparent inset on either side of the viewport. */
private fun Modifier.timelineGlyph(inset: Float) = layout { measurable, constraints ->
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
