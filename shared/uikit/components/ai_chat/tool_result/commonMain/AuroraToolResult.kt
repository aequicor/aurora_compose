package ru.aequicor.uikit.components.ai_chat

import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import ru.aequicor.getPlatform
import ru.aequicor.uikit.chat.*
import ru.aequicor.uikit.components.ai_chat.items.*
import ru.aequicor.uikit.icons.AuroraIcons
import ru.aequicor.uikit.motion.*
import ru.aequicor.uikit.theme.Aurora
import ru.aequicor.uikit.i18n.ai_chat.AuroraStrings as S

/** Emit directly into a chronological list. Event ids must be unique within the list. */
fun LazyListScope.auroraToolResult(
    event: ToolEvent,
    expanded: Boolean,
    onExpandedChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
    services: ChatServices = ChatServices(),
    onAction: (ChatAction) -> Unit = {},
) {
    val prefix = "tool:${event.id.length}:${event.id}"
    item(key = prefix, contentType = "tool-heading") {
        ToolHeader(event, "", expanded, onExpandedChange, modifier)
    }
    if (!event.disclosable) return
    // Keep one stable slot for the reversible transition. A closed slot does not
    // index or compose the result. Remaining rows always have their natural size.
    item(key = "$prefix:panel", contentType = "tool-panel") {
        ToolPanel(event, "", expanded, onExpandedChange, null, services, onAction)
    }
    if (!expanded) return
    event.outputBlocks.forEachIndexed { index, block ->
        val slices = block.slices
        val skip = if (index == 0) 1 else 0
        items(slices.size - skip, key = { "$prefix:$index:${slices.offset(it + skip)}" }, contentType = { block.typeKey }) { row ->
            val state = remember { AgentChatState("tool") }
            val ui = rememberStandaloneChatUi(state, onAction, services)
            Box(Modifier.fillMaxWidth()) {
                OutputSlice(event, "", block, index, row + skip, ui) { onExpandedChange(false) }
                ChatNotice(ui)
            }
            AttachmentDialogs(ui)
        }
    }
}

private val emptyOutput = listOf(ToolContent.Text(""))
// Older read integrations used a filename followed by the file's text.
// Only consume a single, unambiguous name. Independent results stay separate.
internal val ToolEvent.readCaption: String?
    get() {
        if (detailLabel != null || kind != ToolKind.Read || content.size != 2) return null
        val name = content[0] as? ToolContent.Text ?: return null
        val body = content[1] as? ToolContent.Text ?: return null
        if (name.path != null || body.path != null || body.text.isBlank()) return null
        return name.text.takeIf { value ->
            value.length in 3..255 && value.lastIndexOf('.') in 1 until value.lastIndex &&
                value.all { it.isLetterOrDigit() || it in "._-" }
        }
    }

internal val ToolEvent.outputBlocks: List<ToolContent> get() =
    if (readCaption != null) listOf(content[1]) else content.ifEmpty { emptyOutput }

internal val ToolContent.typeKey get() = when (this) {
    is ToolContent.Console -> "console"
    is ToolContent.Diff -> "diff"
    is ToolContent.Image -> "image"
    is ToolContent.File -> "file"
    is ToolContent.Code -> "code"
    is ToolContent.Text -> "text"
    is ToolContent.Markdown -> "markdown"
}

@Composable
internal fun ToolHeader(
    event: ToolEvent, stepId: String, open: Boolean, onChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier, ui: ChatUi? = null, before: Boolean = false, after: Boolean = false, standalone: Boolean = false,
) {
    val anchor = rememberDisclosureTarget()
    val target = MessageTarget(MessagePart.Tool, stepId, event.id)
    val inset = if (getPlatform().usesTouchLayout) 40.dp else 18.dp
    val thinking = event.kind == ToolKind.Think
    val expanded = open && event.disclosable
    val toggle = { anchor.hold(); onChange(!expanded) }
    val fold = if (expanded) collapseOption(thinking, toggle) else null
    val child = if (ui != null && event.subagentId != null && ui.state.snapshot.capabilities.showSubagents)
        ui.state.snapshot.subagents.find { it.id == event.subagentId } else null
    Column(Modifier.fillMaxWidth()) {
        ToolCallItem(event.withThinkingLabel(), expanded, event.disclosable, remember { MutableInteractionSource() },
            target, fold, before, after || expanded || child != null || thinking && event.hasOutput, inset, null, null,
            if (thinking) rememberUpdatedState(if (expanded) 1f else 0f) else null,
            modifier.then(anchor.modifier), standalone, toggle)
        if (child != null && ui != null) {
            Box(Modifier.workLine().padding(start = inset, end = Aurora.spacing.small)) {
                ChatButton("${child.title} · ${child.status.label.text}", Modifier.testTag("subagent-${child.id}"),
                    icon = AuroraIcons.User) {
                    ui.child = child.id
                    ui.emit(ChatAction.OpenSubagent(ui.state.chatId, child.id))
                }
            }
        }
    }
}

@Composable
private fun collapseOption(thinking: Boolean, close: () -> Unit) = ChatOption(
    if (thinking) S.ChatCollapseReasoning.text else S.ChatCollapseTool.text, ChatIcons.Minus, choose = close,
)

@Composable
internal fun OutputSlice(
    event: ToolEvent, stepId: String, block: ToolContent, index: Int, row: Int, ui: ChatUi, close: () -> Unit,
) {
    val slices = block.slices
    val target = MessageTarget(MessagePart.Output, stepId, event.id, blockIndex = index, offset = slices.offset(row))
    val fragment = remember(slices, row) { slices.text(row) }
    Box(Modifier.workLine()) {
        ToolOutputFragment(event, block, fragment, row == 0, row == slices.size - 1, ui, target,
            collapseOption(event.kind == ToolKind.Think, close),
            if (getPlatform().usesTouchLayout) 40.dp else 18.dp, Aurora.spacing.small)
    }
}

@Composable
internal fun ToolPanel(
    event: ToolEvent, stepId: String, expanded: Boolean, onChange: (Boolean) -> Unit,
    owner: ChatUi?, services: ChatServices = ChatServices(), onAction: (ChatAction) -> Unit = {},
) {
    val motion = workSection(expanded)
    Column {
        if (event.kind == ToolKind.Think && event.hasOutput) {
            val preview = workSection(!expanded)
            WorkDetails(preview) {
                LazyThinkingPreview(event, { onChange(true) }, if (getPlatform().usesTouchLayout) 40.dp else 18.dp, stepId)
            }
        }
        WorkDetails(motion, fade = true) {
            val ui = owner ?: rememberStandaloneChatUi(remember { AgentChatState("tool") }, onAction, services)
            OutputSlice(event, stepId, event.outputBlocks.first(), 0, 0, ui) { onChange(false) }
            if (owner == null) {
                Box { ChatNotice(ui) }
                AttachmentDialogs(ui)
            }
        }
    }
}
