package ru.aequicor.uikit.components.ai_chat

import ru.aequicor.getPlatform
import ru.aequicor.uikit.chat.*
import ru.aequicor.uikit.motion.AnswerHandoffScenario
import ru.aequicor.uikit.motion.LongAnswerHandoffScenario
import ru.aequicor.uikit.motion.ChatDisclosureMotion
import ru.aequicor.uikit.motion.LocalMotionFrame
import ru.aequicor.uikit.motion.answerHandoff
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.text.BasicText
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

/** Compatibility entry point for the combined response. */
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
    AuroraAgentResponse(message, modifier, title, expanded, onExpandedChange, services, onAction)
}

/** One response surface. Only the history above the answer is collapsible. */
@Composable
fun AuroraAgentResponse(
    message: AgentMessage,
    modifier: Modifier = Modifier,
    title: String? = null,
    expanded: Boolean? = null,
    onExpandedChange: ((Boolean) -> Unit)? = null,
    services: ChatServices = ChatServices(),
    onAction: (ChatAction) -> Unit = {},
) {
    key(message.id) {
        if (message.workSteps.isNotEmpty()) {
            HistoryPanel(message, modifier, title, expanded, onExpandedChange, services, onAction, withAnswer = true)
        } else {
            Column(modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(Aurora.spacing.small)) {
                if (!message.interim.isNullOrBlank()) {
                    AuroraStreamingText(message.interim, message.status == ReplyStatus.Running,
                        onLink = { onAction(ChatAction.OpenLink(it)) })
                }
                val state = remember { AgentChatState(message.id) }
                Answer(message, null, rememberStandaloneChatUi(state, onAction, services))
            }
        }
    }
}

@Composable
private fun Answer(message: AgentMessage, motion: ChatDisclosureMotion?, ui: ChatUi) {
    if (message.text.isBlank()) return
    val inset = if (getPlatform().usesTouchLayout) 40.dp else 18.dp
    val streaming = message.status == ReplyStatus.Running
    CompositionLocalProvider(LocalResponseWordLayout provides streaming) {
        AuroraStreamingText(message.text, streaming,
            modifier = if (motion == null) Modifier else Modifier.answerHandoff(motion, inset, Aurora.spacing.small),
            presentation = StreamingTextPresentation.Response,
        ) { text -> WorkMarkdown(text, ui) }
    }
}

/** A change of reply status only moves the document. Both positions use the chat renderer. */
@Composable
internal fun WorkMarkdown(text: String, ui: ChatUi, modifier: Modifier = Modifier) {
    val draft = remember(text) { ChatDraft(text) }
    ReadDocument(draft, ui, modifier)
}

@Composable
private fun HistoryPanel(
    message: AgentMessage, modifier: Modifier, title: String?, expanded: Boolean?,
    onExpandedChange: ((Boolean) -> Unit)?, services: ChatServices, onAction: (ChatAction) -> Unit,
    withAnswer: Boolean = false,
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
    var lastResult by remember { mutableStateOf<String?>(null) }
    val replay = LocalMotionFrame.current?.scenario.let { it == AnswerHandoffScenario || it == LongAnswerHandoffScenario }
    if (withAnswer && (running || open || !visible)) SideEffect {
        lastResult = if (running && open) steps.lastOrNull()?.summary else null
    }
    val promoted = message.status == ReplyStatus.Completed && !open && visible &&
        (replay || lastResult == message.text || lastResult?.endsWith("\n\n" + message.text) == true)
    Box(modifier.fillMaxWidth()) {
        Column(Modifier.fillMaxWidth().testTag("agent-response-card").clip(shape)
            .background(colors.surfaceContainer).border(1.dp, colors.border, shape)) {
            Column(Modifier.fillMaxWidth().testTag("work-history-view")) {
                WorkHeader(
                    message, open, heading, toggle, controls, MessageReveal.Visible, transition,
                    null, anchor.modifier,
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
            if (withAnswer && message.text.isNotBlank()) {
                if (open || visible) Box(Modifier.fillMaxWidth().height(1.dp).background(colors.borderStrong))
                Box(Modifier.fillMaxWidth().padding(horizontal = Aurora.spacing.medium, vertical = Aurora.spacing.small)) {
                    Answer(message, transition.takeIf { promoted }, ui)
                }
            }
        }
        ChatNotice(ui)
    }
    AttachmentDialogs(ui)
}
