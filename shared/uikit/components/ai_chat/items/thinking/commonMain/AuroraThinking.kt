package ru.aequicor.uikit.components.ai_chat.items

import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import ru.aequicor.getPlatform
import ru.aequicor.uikit.chat.*
import ru.aequicor.uikit.components.ai_chat.*
import ru.aequicor.uikit.motion.*
import ru.aequicor.uikit.i18n.ai_chat.AuroraStrings as S

/** Displays only the activity summary supplied by the host. */
@Composable
fun AuroraThinking(
    text: String,
    modifier: Modifier = Modifier,
    title: String = S.ChatToolReason.text,
    streaming: Boolean = false,
    markdown: Boolean = true,
    expanded: Boolean? = null,
    onExpandedChange: ((Boolean) -> Unit)? = null,
    services: ChatServices = ChatServices(),
    onAction: (ChatAction) -> Unit = {},
) {
    StandaloneThinking(text, modifier, title, streaming, markdown, expanded, onExpandedChange, services, onAction)
}

@Composable
internal fun StandaloneThinking(
    text: String, modifier: Modifier, title: String, streaming: Boolean, markdown: Boolean,
    expanded: Boolean?, onExpandedChange: ((Boolean) -> Unit)?,
    services: ChatServices, onAction: (ChatAction) -> Unit,
    activity: Boolean = false, content: (@Composable (String) -> Unit)? = null,
) {
    val state = remember { AgentChatState("thinking") }
    val ui = rememberStandaloneChatUi(state, onAction, services)
    val target = MessageTarget(MessagePart.Tool, eventId = "thinking")
    val region = rememberMessageRegion(target.copy(part = MessagePart.Output))
    val anchor = rememberDisclosureTarget()
    var local by remember { mutableStateOf(false) }
    val open = expanded ?: local
    val event = ToolEvent(
        "thinking", title, if (streaming) WorkStatus.Running else WorkStatus.Completed,
        ToolKind.Think, listOf(if (markdown) ToolContent.Markdown(text) else ToolContent.Text(text)),
    )
    Box(modifier.fillMaxWidth()) {
        WorkEventSlot(motion = null) {
            ThinkingItem(
                event, ui, open, target, region, fold = null, before = false,
                inset = if (getPlatform().usesTouchLayout) 40.dp else 18.dp,
                entrance = null, modifier = if (activity) anchor.modifier.testTag("stream-toggle") else anchor.modifier,
                activity = activity, content = content,
            ) {
                anchor.hold()
                if (expanded == null) local = !open
                onExpandedChange?.invoke(!open)
            }
        }
        ChatNotice(ui)
    }
}

@Composable
internal fun ThinkingItem(
    event: ToolEvent, ui: ChatUi, open: Boolean, target: MessageTarget, region: MessageRegion,
    fold: ChatOption?, before: Boolean, inset: Dp, entrance: WorkArrival?, modifier: Modifier,
    activity: Boolean = false, content: (@Composable (String) -> Unit)? = null, standalone: Boolean = false,
    toggle: () -> Unit,
) {
    val interaction = remember { MutableInteractionSource() }
    val focus = remember { FocusRequester() }
    val touch = getPlatform().usesTouchLayout
    val activate = {
        // The preview ceases to be a button when open. Keep keyboard navigation
        // on the persistent heading, including after a pointer activation.
        if (!touch) focus.requestFocus()
        toggle()
    }
    val motion = reasoningProgress(open, activity)
    if (activity) observeMotion("streaming-text") {
        mapOf("alpha" to motion.value, "reveal" to motion.value)
    }
    if (!activity) observeMotion("thinking") {
        mapOf("reveal" to motion.value)
    }
    // Keep the prefix clock mounted through toggles and the first empty packet.
    val streaming = event.status == WorkStatus.Running
    val markdown = event.content.any { it is ToolContent.Markdown }
    val completion = LocalMotionFrame.current?.takeIf { it.scenario == ThinkingCompletionScenario }
    val text = if (motion.value == 0f && !open && event.content.any {
            (it is ToolContent.Text || it is ToolContent.Markdown) && it.body.length > PreviewWindow
        }) {
        thinkingPreviewSource(event.content, completion?.let { it.thinkingTail > 0f } ?: streaming)
    } else event.thoughtText
    val source = streamSource(text, streaming && completion == null, markdown)
    val hasBody = source.isNotBlank()
    ToolCallItem(
        event, open, hasBody, interaction, target, fold, before,
        after = hasBody, inset, entrance, next = null, motion, modifier.focusRequester(focus), standalone, activate,
    )
    if (hasBody) {
        ReasoningBody(
            event, source, ui, region, fold, open, motion, inset, entrance, interaction, activity, content, activate,
        )
    }
}
