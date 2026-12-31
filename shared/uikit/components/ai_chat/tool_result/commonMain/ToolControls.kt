package ru.aequicor.uikit.components.ai_chat

import androidx.compose.foundation.background
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsHoveredAsState
import androidx.compose.foundation.layout.*
import androidx.compose.material3.Icon
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.PointerIcon
import androidx.compose.ui.input.pointer.pointerHoverIcon
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.*
import androidx.compose.ui.unit.*
import ru.aequicor.getPlatform
import ru.aequicor.uikit.chat.*
import ru.aequicor.uikit.components.TooltipAnchor
import ru.aequicor.uikit.motion.*
import ru.aequicor.uikit.primitives.auroraClickable
import ru.aequicor.uikit.primitives.rememberFocusVisibility
import ru.aequicor.uikit.theme.Aurora
import ru.aequicor.uikit.i18n.ai_chat.AuroraStrings as S

/** The icon retains its target when its state changes. Hover tints the action
 * itself. The surrounding code, toolbar and file row keep their normal fill. */
@Composable
internal fun TranscriptAction(
    icon: ImageVector,
    label: String,
    modifier: Modifier = Modifier,
    size: Dp = 32.dp,
    tint: Color = Aurora.colors.chatActionTint.copy(alpha = 26f / 255),
    enabled: Boolean = true,
    completed: Boolean = false,
    onClick: () -> Unit,
) {
    val touch = getPlatform().usesTouchLayout
    val input = remember { MutableInteractionSource() }
    val focus = rememberFocusVisibility()
    val hovered by input.collectIsHoveredAsState()
    val active = enabled && (hovered || focus.visible)
    val colors = Aurora.colors
    val copied = S.ChatCopied.text
    TooltipAnchor(label, retainOnPopupHover = true, ready = { inside ->
        val allowed = enabled && !touch && !completed
        val ready = workTooltipVisible(inside && allowed)
        allowed && ready
    }) {
        Box(modifier.size(if (touch) 48.dp else size).then(focus.observer)
            .pointerHoverIcon(if (enabled) PointerIcon.Hand else PointerIcon.Default)
            .background(if (active) tint else Color.Transparent, Aurora.shapes.small)
            .semantics {
                if (completed) {
                    stateDescription = copied
                    liveRegion = LiveRegionMode.Polite
                }
            }.auroraClickable(Aurora.shapes.small, input, enabled, onClick = onClick),
            contentAlignment = Alignment.Center) {
            Icon(if (completed) TranscriptIcons.Check else icon, label, Modifier.size(16.dp),
                tint = if (enabled) colors.chatInk else colors.chatMetadata)
        }
    }
}

@Composable
internal fun WorkCopyButton(
    event: ToolEvent, ui: ChatUi, block: ToolContent? = event.content.firstOrNull(), blockIndex: Int = 0,
) {
    val command = (block as? ToolContent.Console)?.command.orEmpty()
    val enabled = command.isNotBlank() || block?.source?.isNotBlank() == true
    val suffix = if (blockIndex == 0) "" else "-$blockIndex"
    var copies by remember(block) { mutableIntStateOf(0) }
    val done = key(block) { copyFeedback(copies) }
    val copy = rememberMessageCopy(ui) { copies++ }
    TranscriptAction(
        TranscriptIcons.Copy, S.ChatCopyOutput.text, Modifier.testTag("copy-output-${event.id}$suffix"),
        size = 24.dp,
        enabled = enabled, completed = done,
    ) {
        val output = block?.body.orEmpty().ifBlank { command }
        if (block is ToolContent.Markdown) copy(output, output) else copy.source(output)
    }
}
