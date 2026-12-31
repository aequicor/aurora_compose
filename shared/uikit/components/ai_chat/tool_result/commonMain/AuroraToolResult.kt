package ru.aequicor.uikit.components.ai_chat

import ru.aequicor.uikit.chat.*
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import ru.aequicor.getPlatform
import ru.aequicor.uikit.motion.WorkEventSlot
import ru.aequicor.uikit.theme.Aurora

/**
 * Show a tool call, its formatted output and files without a conversation feed.
 * An uncontrolled disclosure is reset when the event ID changes.
 */
@Composable
fun AuroraToolResult(
    event: ToolEvent,
    modifier: Modifier = Modifier,
    expanded: Boolean? = null,
    onExpandedChange: ((Boolean) -> Unit)? = null,
    services: ChatServices = ChatServices(),
    onAction: (ChatAction) -> Unit = {},
) {
    key(event.id) {
        val state = remember { AgentChatState("tool") }
        val ui = rememberStandaloneChatUi(state, onAction, services)
        var local by remember { mutableStateOf(false) }
        val shape = Aurora.shapes.large
        val colors = Aurora.colors
        val space = Aurora.spacing
        val streaming = event.tool == ToolKind.Reasoning && event.status == WorkStatus.Running
        Box(modifier.fillMaxWidth().testTag("tool-result")) {
            Column(Modifier.fillMaxWidth().clip(shape).background(colors.surfaceContainer)
                .border(1.dp, colors.border, shape).padding(horizontal = space.medium, vertical = space.small)) {
                WorkEventSlot(motion = null, streamingThought = streaming) {
                    ToolEventRow(
                        event, "result", expanded ?: local, { next ->
                            if (expanded == null) local = next
                            onExpandedChange?.invoke(next)
                        }, ui, before = false, after = false,
                        inset = if (getPlatform().usesTouchLayout) 40.dp else 18.dp, entrance = null, next = null,
                    )
                }
            }
            ChatNotice(ui)
        }
        AttachmentDialogs(ui)
    }
}
