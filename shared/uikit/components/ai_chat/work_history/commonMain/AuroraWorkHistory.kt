package ru.aequicor.uikit.components.ai_chat

import ru.aequicor.uikit.chat.*
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.text.BasicText
import androidx.compose.foundation.text.selection.rememberSelectionState
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import ru.aequicor.uikit.motion.ChatHistoryReveal
import ru.aequicor.uikit.motion.MessageReveal
import ru.aequicor.uikit.motion.chatDisclosure
import ru.aequicor.uikit.motion.rememberDisclosureTarget
import ru.aequicor.uikit.theme.Aurora
import ru.aequicor.uikit.theme.LocalWorkTextStyle
import ru.aequicor.uikit.i18n.ai_chat.AuroraStrings as S

/**
 * A transcript of the work done for one response. A running plan opens automatically.
 * Pass [expanded] to control the outer disclosure. Step and tool choices use their stable IDs.
 */
@Composable
fun AuroraWorkHistory(
    steps: List<WorkStep>,
    modifier: Modifier = Modifier,
    title: String? = null,
    expanded: Boolean? = null,
    onExpandedChange: ((Boolean) -> Unit)? = null,
    services: ChatServices = ChatServices(),
    onAction: (ChatAction) -> Unit = {},
) {
    val running = steps.any { it.status == WorkStatus.Running }
    val message = remember(steps, running) {
        AgentMessage("history", steps = steps, status = if (running) ReplyStatus.Running else ReplyStatus.Completed)
    }
    HistoryPanel(message, modifier, title, expanded, onExpandedChange, services, onAction)
}

/** Keep the answer outside the disclosure, including for a reply with no work items. */
@Composable
fun AuroraWorkHistoryWithAnswer(
    message: AgentMessage,
    modifier: Modifier = Modifier,
    title: String? = null,
    expanded: Boolean? = null,
    onExpandedChange: ((Boolean) -> Unit)? = null,
    services: ChatServices = ChatServices(),
    onAction: (ChatAction) -> Unit = {},
) {
    key(message.id) {
        Column(modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(Aurora.spacing.small)) {
            if (message.workSteps.isNotEmpty()) {
                HistoryPanel(message, Modifier, title, expanded, onExpandedChange, services, onAction)
            } else if (!message.interim.isNullOrBlank()) {
                AuroraStreamingText(message.interim, message.status == ReplyStatus.Running,
                    onLink = { onAction(ChatAction.OpenLink(it)) })
            }
            if (message.text.isNotBlank()) {
                AuroraStreamingText(message.text, message.status == ReplyStatus.Running,
                    presentation = StreamingTextPresentation.Response, onLink = { onAction(ChatAction.OpenLink(it)) })
            }
        }
    }
}

@Composable
private fun HistoryPanel(
    message: AgentMessage, modifier: Modifier, title: String?, expanded: Boolean?,
    onExpandedChange: ((Boolean) -> Unit)?, services: ChatServices, onAction: (ChatAction) -> Unit,
) {
    val steps = message.workSteps
    val running = message.status == ReplyStatus.Running
    val state = remember { AgentChatState("history") }
    val ui = rememberStandaloneChatUi(state, onAction, services)
    val disclosure = remember { WorkDisclosure(initiallyRunning = false) }
    var manual by remember(running) { mutableStateOf<Boolean?>(null) }
    val open = expanded ?: manual ?: running
    val controls = remember { MutableInteractionSource() }
    val anchor = rememberDisclosureTarget()
    val heading = title?.takeIf { it.isNotBlank() } ?: workTitle(steps.size)
    val transition = chatDisclosure(open, controls, finishing = !open && expanded == null && manual == null)
    val visible by remember(transition) { derivedStateOf { transition.progress > 0f } }
    val shape = Aurora.shapes.large
    val colors = Aurora.colors
    val toggle = {
        anchor.hold()
        if (expanded == null) manual = !open
        onExpandedChange?.invoke(!open)
        Unit
    }
    Box(modifier.fillMaxWidth().testTag("work-history-view")) {
        Column(Modifier.fillMaxWidth().clip(shape).background(colors.surfaceContainer)
            .border(1.dp, colors.border, shape)) {
            WorkHeader(
                message, open, heading, toggle, controls, MessageReveal.Visible, transition,
                rememberSelectionState(), rememberMessageRegion(MessageTarget(MessagePart.History)), anchor.modifier,
                titleStyle = Aurora.typography.bodySmall.copy(platformStyle = LocalWorkTextStyle.current),
            )
            if (open || visible) {
                ChatHistoryReveal(transition) {
                    if (steps.isEmpty()) {
                        BasicText(S.ChatNoHistory.text, Modifier.fillMaxWidth().padding(Aurora.spacing.medium),
                            style = Aurora.typography.bodySmall.copy(color = colors.chatMetadata))
                    } else WorkHistory(message, ui, disclosure, collapse = null)
                }
            }
        }
        ChatNotice(ui)
    }
    AttachmentDialogs(ui)
}
