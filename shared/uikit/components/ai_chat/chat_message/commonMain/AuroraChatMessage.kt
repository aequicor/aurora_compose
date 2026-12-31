package ru.aequicor.uikit.components.ai_chat

import ru.aequicor.uikit.chat.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.text.BasicText
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.key.*
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInWindow
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.round
import androidx.compose.ui.zIndex
import ru.aequicor.getPlatform
import ru.aequicor.uikit.motion.*
import ru.aequicor.uikit.primitives.rememberFocusVisibility
import ru.aequicor.uikit.theme.Aurora
import ru.aequicor.uikit.i18n.ai_chat.AuroraStrings as S

/** A single row without a conversation controller. A custom body keeps the status and time. */
@Composable
fun AuroraChatMessage(
    message: ChatMessage,
    modifier: Modifier = Modifier,
    actions: List<MessageAction> = emptyList(),
    content: (@Composable (ChatMessage) -> Unit)? = null,
) {
    ChatMessageView(message, modifier, actions, content, onOpenReply = null)
}

/** A host with its own transcript can resolve the same target as the chat widget. */
@Composable
fun AuroraChatMessage(
    message: ChatMessage,
    onOpenReply: (MessageReference) -> Unit,
    modifier: Modifier = Modifier,
    actions: List<MessageAction> = emptyList(),
) {
    ChatMessageView(message, modifier, actions, content = null, onOpenReply = onOpenReply)
}

@Composable
private fun ChatMessageView(
    message: ChatMessage,
    modifier: Modifier,
    actions: List<MessageAction>,
    content: (@Composable (ChatMessage) -> Unit)?,
    onOpenReply: ((MessageReference) -> Unit)?,
) {
    val touch = getPlatform().usesTouchLayout
    val author = if (message is UserMessage) S.ChatYou.text else S.ChatAgent.text
    BoxWithConstraints(modifier.smoothContentSize().fillMaxWidth()) {
        val hold = touch && maxWidth < MessageRail + (MessageTouchTarget + Aurora.spacing.extraSmall) * 2
        key(message.id) {
            val menu = remember { ChatMenuState() }
            val pointer = remember { MessageHoverArea(menu) }
            val shortcut = if (actions.isEmpty()) Modifier else Modifier.onPreviewKeyEvent {
                if (it.key == Key.F10 && it.isShiftPressed && it.type == KeyEventType.KeyDown) {
                    menu.show()
                    true
                } else false
            }
            MessageFrameRow(message, actions, shortcut, menu, pointer, touch, hold) { surface ->
                var origin by remember { mutableStateOf(Offset.Zero) }
                val target = if (hold && actions.isNotEmpty()) Modifier
                    .onGloballyPositioned { origin = it.positionInWindow() }
                    .messageHold(S.ChatMore.text) { point -> menu.show(point?.let { (origin + it).round() }) }
                else Modifier
                Box(surface.then(target).testTag("message-${message.id}").semantics { stateDescription = author }
                    .then(pointer.body).messageFace(message)) {
                    key(content == null) {
                        MessageAnswer(message, touch) { onLayout ->
                            if (content != null) Column { content(message) } else PlainMessage(message, onLayout, onOpenReply)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun PlainMessage(
    message: ChatMessage, onLayout: (TextLayoutResult) -> Unit, onOpenReply: ((MessageReference) -> Unit)?,
) {
    val user = message as? UserMessage
    val agent = message as? AgentMessage
    val error = user?.error ?: agent?.error
    val text = user?.content?.markdown ?: message.text
    val caption = Aurora.typography.caption
    val colors = Aurora.colors
    SelectionContainer {
        Column(verticalArrangement = Arrangement.spacedBy(Aurora.spacing.extraSmall)) {
            if (message is RequestRecord) RequestRecordSummary(message)
            user?.files?.forEach { Text(it.name, style = caption, color = colors.chatInk) }
            user?.content?.replyTo?.let {
                AuroraMessageReply(it, fromUser = it.author == S.ChatYou.text, onFollow = onOpenReply)
            }
            if (text.isNotEmpty()) BasicText(
                text, Modifier.testTag("message-text-${message.id}"), style = messageStyle(),
                onTextLayout = { if (error == null) onLayout(it) },
            ) else if (agent != null && (agent.status == ReplyStatus.Running || !agent.interim.isNullOrBlank())) {
                Text(agent.interim?.takeIf { it.isNotBlank() } ?: S.ChatWorking.text,
                    style = caption, color = colors.chatMetadata)
            }
            agent?.files?.forEach { Text(it.name, style = caption, color = colors.chatInk) }
            if (error != null) Text(error, style = Aurora.typography.bodySmall, color = colors.danger)
        }
    }
}

/** The widget wraps this surface in its work header and selection handlers. */
@Composable
internal fun MessageFrameRow(
    message: ChatMessage, actions: List<MessageAction>, modifier: Modifier, menu: ChatMenuState,
    pointer: MessageHoverArea, touch: Boolean, holdForActions: Boolean,
    overlay: MessageReveal = MessageReveal.Hidden,
    body: @Composable (Modifier) -> Unit,
) {
    val outgoing = message is UserMessage
    val focus = rememberFocusVisibility()
    val badge = messageBadge(pointer.connected, pointer.overBubble, touch || focus.visible, menu.open, message is AgentMessage)
    SideEffect { pointer.interactive = actions.isNotEmpty() && !touch && badge.interactive }
    val row = if (touch) modifier else modifier.zIndex(if (overlay.drawn) 1f else 0f).then(pointer.observer)
    MessageRow(outgoing, touch, row, body = {
        body(Modifier.widthIn(max = when {
            outgoing && (touch || message.files.isNotEmpty()) -> 520.dp
            else -> agentMessageWidth(touch)
        }))
    }, badge = {
        ChatMenu(
            if (touch) ChatIcons.More else TranscriptIcons.Expand, S.ChatMore.text, actions,
            Modifier.testTag("message-menu-${message.id}").then(focus.observer).then(pointer.trigger),
            badge = badge, controller = menu, message = true, outgoing = outgoing,
            canHover = !touch && badge.interactive, holdForActions = holdForActions,
        )
    })
}

@Composable
internal fun Modifier.messageFace(message: ChatMessage, overlay: MessageReveal = MessageReveal.Hidden): Modifier {
    val colors = Aurora.colors
    val shape = Aurora.shapes.large
    val fill = if (message is UserMessage) colors.chatOutgoing else colors.surfaceContainer
    val edge = when {
        message !is UserMessage -> colors.border
        message.delivery == Delivery.Failed -> colors.danger
        else -> null
    }
    return messageSurface(shape, fill, edge, overlay).graphicsLayer {
        this.shape = shape.joiningHeader(overlay.opacity)
        clip = true
    }
}

@Composable
internal fun MessageAnswer(
    message: ChatMessage, touch: Boolean, workWidth: Dp? = null,
    motion: ChatDisclosureMotion = ChatDisclosureMotion.Closed,
    content: @Composable ((TextLayoutResult) -> Unit) -> Unit,
) {
    val user = message as? UserMessage
    val agent = message as? AgentMessage
    val colors = Aurora.colors
    TimestampLayout(message, touch, expandedWidth = workWidth, motion = motion, status = {
        when {
            user?.delivery == Delivery.Sending -> Text(S.ChatSending.text, style = Aurora.typography.caption, color = colors.chatMetadata)
            user?.delivery == Delivery.Failed -> Text(S.ChatDeliveryError.text, style = Aurora.typography.caption, color = colors.danger)
            agent?.status == ReplyStatus.Stopped -> Text(S.ChatStopped.text, style = Aurora.typography.caption, color = colors.chatMetadata)
            agent?.status == ReplyStatus.Failed -> Text(S.ChatStatusError.text, style = Aurora.typography.caption, color = colors.danger)
        }
    }, content = content)
}

@Composable
internal fun RequestRecordSummary(message: RequestRecord) {
    val colors = Aurora.colors
    Text(message.prompt, style = Aurora.typography.label, color = colors.primary, fontWeight = FontWeight.Medium)
    if (message.outcome != RequestOutcome.Accepted) {
        Text(if (message.outcome == RequestOutcome.Expired) S.ChatExpired.text else S.ChatClosed.text,
            color = colors.warning, style = Aurora.typography.caption)
    }
}
