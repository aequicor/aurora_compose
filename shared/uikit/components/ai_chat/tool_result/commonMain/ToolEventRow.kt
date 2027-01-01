package ru.aequicor.uikit.components.ai_chat

import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.*
import ru.aequicor.uikit.chat.*
import ru.aequicor.uikit.components.ai_chat.items.*
import ru.aequicor.uikit.icons.AuroraIcons
import ru.aequicor.uikit.motion.WorkArrival
import ru.aequicor.uikit.motion.WorkDetails
import ru.aequicor.uikit.motion.rememberDisclosureTarget
import ru.aequicor.uikit.motion.workSection
import ru.aequicor.uikit.theme.Aurora
import ru.aequicor.uikit.i18n.ai_chat.AuroraStrings as S

/** ACP providers may send a marker or a task description instead of a localized label. */
@Composable
internal fun ToolEvent.withThinkingLabel(): ToolEvent {
    if (kind != ToolKind.Think) return this
    val label = S.ChatToolReason.text
    return if (title == label) this else copy(title = label)
}

@Composable
internal fun ToolEventRow(
    event: ToolEvent, stepId: String, open: Boolean, onOpenChange: (Boolean) -> Unit, ui: ChatUi,
    before: Boolean, after: Boolean, inset: Dp, entrance: WorkArrival?, next: WorkArrival?, standalone: Boolean,
) {
    val space = Aurora.spacing
    val hasOutput = event.disclosable
    val anchor = rememberDisclosureTarget()
    val callTarget = MessageTarget(MessagePart.Tool, stepId, event.id)
    val resultTarget = callTarget.copy(part = MessagePart.Output)
    val resultRegion = rememberMessageRegion(resultTarget)
    val reasoning = event.kind == ToolKind.Think
    val fold = if (open && hasOutput) ChatOption(
        if (reasoning) S.ChatCollapseReasoning.text else S.ChatCollapseTool.text, ChatIcons.Minus,
    ) {
        anchor.hold()
        onOpenChange(false)
    } else null
    val change = {
        anchor.hold()
        onOpenChange(!open)
    }
    if (reasoning && event.subagentId == null && event.content.size <= 1 &&
        (event.content.isEmpty() || event.content.first() is ToolContent.Text || event.content.first() is ToolContent.Markdown)) {
        ThinkingItem(event.withThinkingLabel(), ui, open, callTarget, resultRegion, fold, before, inset, entrance,
            anchor.modifier, standalone = standalone, toggle = change)
        return
    }
    val child = event.subagentId?.takeIf { ui.state.snapshot.capabilities.showSubagents }
        ?.let { id -> ui.state.snapshot.subagents.find { it.id == id } }
    val panel = if (hasOutput) workSection(open) else null
    val hasDetails = panel?.present == true || child != null
    ToolCallItem(event.withThinkingLabel(), open, hasOutput, remember { MutableInteractionSource() }, callTarget, fold,
        before, after || hasDetails || reasoning && hasOutput, inset, entrance, next.takeUnless { hasDetails },
        if (reasoning) rememberUpdatedState(if (open) 1f else 0f) else null, anchor.modifier, standalone, change)
    if (reasoning && hasOutput) {
        WorkDetails(workSection(!open)) {
            LazyThinkingPreview(event, change, inset, stepId)
        }
    }
    if (child != null) {
        Box(Modifier.workLine().padding(start = inset, end = space.small)) {
            ChatButton("${child.title} · ${child.status.label.text}", Modifier.testTag("subagent-${child.id}"),
                icon = AuroraIcons.User) {
                ui.child = child.id
                ui.emit(ChatAction.OpenSubagent(ui.state.chatId, child.id))
            }
        }
    }
    if (panel == null) return
    WorkDetails(panel, fade = true, modifier = Modifier.workLine()) {
        ToolOutputBody(event, ui, resultTarget, fold, inset, space.small)
    }
}
