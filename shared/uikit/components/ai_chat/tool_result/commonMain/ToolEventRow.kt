package ru.aequicor.uikit.components.ai_chat

import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.*
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.*
import androidx.compose.ui.text.*
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.*
import ru.aequicor.uikit.chat.*
import ru.aequicor.uikit.components.ai_chat.items.*
import ru.aequicor.uikit.icons.AuroraIcons
import ru.aequicor.uikit.motion.WorkArrival
import ru.aequicor.uikit.motion.WorkDetails
import ru.aequicor.uikit.motion.rememberDisclosureTarget
import ru.aequicor.uikit.motion.workSection
import ru.aequicor.uikit.theme.Aurora
import ru.aequicor.uikit.tokens.AuroraStrings as S

@Composable
internal fun ToolEventRow(
    event: ToolEvent, stepId: String, open: Boolean, onOpenChange: (Boolean) -> Unit, ui: ChatUi,
    before: Boolean, after: Boolean, inset: Dp, entrance: WorkArrival?, next: WorkArrival?,
) {
    val colors = Aurora.colors
    val space = Aurora.spacing
    val hasOutput = event.disclosable
    val anchor = rememberDisclosureTarget()
    val callTarget = MessageTarget(MessagePart.Tool, stepId, event.id)
    val resultTarget = callTarget.copy(part = MessagePart.Output)
    val resultRegion = rememberMessageRegion(resultTarget)
    val reasoning = event.tool == ToolKind.Reasoning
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
    if (reasoning && (event.details.isNotEmpty() || event.status == WorkStatus.Running) && event.command == null && event.subagentId == null &&
        event.files.isEmpty() && (event.kind == OutputKind.Text || event.kind == OutputKind.Markdown)) {
        ThinkingItem(event, ui, open, callTarget, resultRegion, fold, before, inset, entrance, anchor.modifier, change)
        return
    }
    val child = event.subagentId?.takeIf { ui.state.snapshot.capabilities.showSubagents }
        ?.let { id -> ui.state.snapshot.subagents.find { it.id == id } }
    val panel = if (hasOutput) workSection(open) else null
    val hasDetails = panel?.present == true || child != null
    ToolCallItem(event, open, hasOutput, remember { MutableInteractionSource() }, callTarget, fold,
        before, after || hasDetails, inset, entrance, next.takeUnless { hasDetails }, null, anchor.modifier, change)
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
    val type = event.tool.callAppearance().second
    val style = Aurora.typography.label.copy(color = colors.chatInk, fontWeight = FontWeight.Normal, platformStyle = null)
    val meta = Aurora.typography.caption.copy(color = colors.chatMetadata, platformStyle = null)
    val operation = Aurora.typography.bodySmall.copy(color = colors.chatMetadata, platformStyle = null)
    // Keep the rail outside the fading content. Its height is exactly the
    // visible, clipped part of this result, even when this is the last call.
    WorkDetails(panel, fade = true, modifier = Modifier.workLine()) {
        ToolOutputBody(
            event, ui, resultTarget, resultRegion, fold, type.text, style, meta, operation,
            inset = inset, endInset = space.small,
        )
    }
}
