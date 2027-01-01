package ru.aequicor.uikit.pages.ai_chat.chat_message

import androidx.compose.foundation.layout.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import ru.aequicor.uikit.components.ai_chat.*
import ru.aequicor.uikit.chat.*
import ru.aequicor.uikit.gallery.*
import ru.aequicor.uikit.gallery.motion.rememberExampleValue
import ru.aequicor.uikit.tokens.AuroraStrings as S

import ru.aequicor.uikit.pages.motion.aiChatMessageMotion

internal val page = Page(
    addedAt = kotlin.time.Instant.parse("2026-12-31T06:24:36.446855Z"),
    section = aiChat.section,
    group = aiChat,
    title = S.ChatMessageTitle,
    codeName = "AuroraChatMessage",
    description = S.ChatMessageDescription,
    searchAliases = S.ChatMessageKeywords,
    content = { Example() },
    includes = listOf("message-actions", "chat-reference", "chat-reply"),
    related = listOf("agent-chat", "streaming-text", "work-history"),
    preview = { Compact() },
    spec = Specification(
        anatomy = S.ChatMessageAnatomy,
        variants = S.ChatMessageVariants,
        states = S.ChatMessageStates,
        sizing = ComponentSizing(
            width = S.ChatMessageLayoutWidth,
            height = S.ChatMessageLayoutHeight,
            padding = S.ChatMessageLayoutPadding,
        ),
        behavior = S.ChatMessageBehavior,
        motion = aiChatMessageMotion,
        accessibility = S.ChatMessageAccessibility,
        keyboard = S.ChatMessageKeyboard,
        usage = listOf(
            UsageTopic(S.ChatReplySentTitle, S.ChatMessageReplyGuide, UsageExamples.ChatMessageReplyExample),
            UsageTopic(S.ChatMessageDeliveryTitle, S.ChatMessageDeliveryGuide, UsageExamples.ChatMessageDeliveryExample),
            UsageTopic(S.ChatMessageSlotTitle, S.ChatMessageSlotGuide, UsageExamples.ChatMessageSlotExample),
        ),
        requirements = listOf(
            WidgetRequirement("MSG-01", S.ChatMessageTimeTitle, S.ChatMessageTimeRule),
            WidgetRequirement("MSG-02", S.ChatMessageBadgeTitle, S.ChatMessageBadgeRule),
            WidgetRequirement("MSG-03", S.ChatReplySentTitle, S.ChatReplySentRule),
            WidgetRequirement("MSG-04", S.ChatPairTitle, S.ChatPairRule),
        ),
        api = listOf(
            ApiParameter("message: ChatMessage", S.ChatMessageApiMessage),
            ApiParameter("modifier: Modifier = Modifier", S.ApiModifier, inOverview = false),
            ApiParameter("actions: List<MessageAction> = emptyList()", S.ChatMessageApiActions),
            ApiParameter("content: (@Composable (ChatMessage) → Unit)? = null", S.ChatMessageApiContent),
        ),
        overloads = listOf(
            ApiOverload("AuroraChatMessage", listOf(
                ApiParameter("message: ChatMessage", S.ChatMessageApiMessage),
                ApiParameter("onOpenReply: (MessageReference) → Unit", S.ChatMessageReplyApi),
                ApiParameter("modifier: Modifier = Modifier", S.ApiModifier),
                ApiParameter("actions: List<MessageAction> = emptyList()", S.ChatMessageApiActions),
            )),
        ),
        tokens = listOf(Token.Body, Token.Caption, Token.Large, Token.Border, Token.Error, Token.Gap, Token.Spring),
    ),
)

@Composable
private fun Compact() {
    var outgoing by remember { mutableStateOf(false) }
    val message = if (outgoing) UserMessage("tile", ChatDraft(S.ChatMessageQuestion.text), "14:06")
        else AgentMessage("tile", S.ChatMessageAnswer.text, "14:07")
    Box(Modifier.widthIn(max = 320.dp).heightIn(min = 108.dp), contentAlignment = Alignment.Center) {
        AuroraChatMessage(message, Modifier.testTag("chat-message-card"), listOf(
            MessageAction(if (outgoing) S.ChatMessageShowAnswer.text else S.ChatMessageShowPrompt.text) { outgoing = !outgoing },
        ))
    }
}

private enum class Mode(val label: S) {
    Answer(S.ChatAgent), Prompt(S.ChatYou), Sending(S.ChatSending), Failed(S.ChatDeliveryError), Stopped(S.ChatDemoStopped)
}

@Composable
private fun Example() {
    var mode by rememberExampleValue("state", Mode.Answer)
    var custom by rememberExampleValue<String?>("text", null)
    var time by rememberExampleValue("time", "14:07")
    var actions by rememberExampleValue("actions", true)
    val outgoing = mode == Mode.Prompt || mode == Mode.Sending || mode == Mode.Failed
    val prompt = custom ?: S.ChatMessageQuestion.text
    val answer = custom ?: S.ChatMessageAnswer.text
    val text = if (outgoing) prompt else answer
    val delivery = when (mode) {
        Mode.Sending -> Delivery.Sending
        Mode.Failed -> Delivery.Failed
        else -> Delivery.Delivered
    }
    val status = if (mode == Mode.Stopped) ReplyStatus.Stopped else ReplyStatus.Completed
    val message = if (outgoing) UserMessage("demo", ChatDraft(text), time, delivery)
        else AgentMessage("demo", text, time, status = status)
    val label = if (outgoing) S.ChatMessageShowAnswer.text else S.ChatMessageShowPrompt.text
    StatePreview(mode, Mode.entries.map { it to it.label }, { mode = it },
        properties = {
            PropertyText("text", text) { custom = it.replace(QuoteMarker, ' ') }
            PropertyText("time", time) { time = it }
            PropertyToggle("actions", actions) { actions = it }
        },
        code = {
            val user = """UserMessage("demo", ChatDraft(${prompt.kotlinLiteral()}), ${time.kotlinLiteral()}, Delivery.$delivery)"""
            val agent = """AgentMessage("demo", ${answer.kotlinLiteral()}, ${time.kotlinLiteral()}, status = ReplyStatus.$status)"""
            if (!actions) "AuroraChatMessage(${if (outgoing) user else agent})"
            else """var outgoing by remember { mutableStateOf($outgoing) }
var initial by remember { mutableStateOf(true) }
AuroraChatMessage(
    message = when {
        initial -> ${if (outgoing) user else agent}
        outgoing -> UserMessage("demo", ChatDraft(${prompt.kotlinLiteral()}), ${time.kotlinLiteral()})
        else -> AgentMessage("demo", ${answer.kotlinLiteral()}, ${time.kotlinLiteral()})
    },
    actions = listOf(MessageAction(if (outgoing) ${S.ChatMessageShowAnswer.text.kotlinLiteral()} else ${S.ChatMessageShowPrompt.text.kotlinLiteral()}) {
        initial = false
        outgoing = !outgoing
    }),
)"""
        },
    ) {
        Box(Modifier.widthIn(max = 520.dp).heightIn(min = 156.dp), contentAlignment = Alignment.Center) {
            AuroraChatMessage(message, Modifier.testTag("chat-message-demo"),
                actions = if (actions) listOf(MessageAction(label) {
                    mode = if (outgoing) Mode.Answer else Mode.Prompt
                }) else emptyList())
        }
    }
}
