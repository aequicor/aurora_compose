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
import ru.aequicor.uikit.components.AuroraTooltip
import ru.aequicor.uikit.motion.*
import ru.aequicor.uikit.primitives.auroraClickable
import ru.aequicor.uikit.primitives.rememberFocusVisibility
import ru.aequicor.uikit.theme.Aurora
import ru.aequicor.uikit.tokens.AuroraStrings as S

/** The icon retains its target when its state changes. Hover tints the action
 * itself. The surrounding code, toolbar and file row keep their normal fill. */
@Composable
internal fun TranscriptAction(
    icon: ImageVector,
    label: String,
    modifier: Modifier = Modifier,
    size: Dp = 32.dp,
    tint: Color = Color.Transparent,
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
    val ready = workTooltipVisible(active && !touch && !completed)
    AuroraTooltip(label, visible = if (ready) null else false) {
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
internal fun WorkCopyButton(event: ToolEvent, ui: ChatUi) {
    val output = event.details.ifBlank { event.command.orEmpty() }
    var copies by remember(output) { mutableIntStateOf(0) }
    val done = key(output) { copyFeedback(copies) }
    val copy = rememberMessageCopy(ui) { copies++ }
    TranscriptAction(
        TranscriptIcons.Copy, S.ChatCopyOutput.text, Modifier.testTag("copy-output-${event.id}"),
        size = 24.dp, tint = Aurora.colors.chatActionTint.copy(alpha = 26f / 255),
        enabled = output.isNotBlank(), completed = done,
    ) {
        copy(MessageReference(null, output, format = event.kind).asMarkdown(), output)
    }
}
