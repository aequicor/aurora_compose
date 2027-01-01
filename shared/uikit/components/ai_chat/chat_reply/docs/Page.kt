package ru.aequicor.uikit.pages.ai_chat.chat_reply

import androidx.compose.foundation.layout.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import ru.aequicor.uikit.chat.*
import ru.aequicor.uikit.components.AuroraButton
import ru.aequicor.uikit.components.ai_chat.*
import ru.aequicor.uikit.gallery.*
import ru.aequicor.uikit.gallery.motion.LocalExampleRevision
import ru.aequicor.uikit.gallery.motion.rememberExampleValue
import ru.aequicor.uikit.motion.smoothContentSize
import ru.aequicor.uikit.pages.motion.aiChatReplyMotion
import ru.aequicor.uikit.tokens.AuroraStrings as S

internal val page = Page(
    addedAt = kotlin.time.Instant.parse("2026-12-31T13:19:46.111620Z"),
    section = aiChat.section,
    group = aiChat,
    title = S.ChatReplyTitle,
    codeName = "AuroraChatReply",
    description = S.ChatReplyDescription,
    searchAliases = S.ChatReplyKeywords,
    content = { Example() },
    related = listOf("chat-message", "prompt-composer", "chat-reference", "agent-chat"),
    preview = {
        Box(Modifier.widthIn(max = 304.dp).fillMaxWidth().height(132.dp), contentAlignment = Alignment.Center) {
            ReplyInFieldExample()
        }
    },
    spec = Specification(
        anatomy = S.ChatReplyAnatomy,
        variants = S.ChatReplyVariants,
        states = S.ChatReplyStates,
        sizing = ComponentSizing(
            width = S.ChatReplyLayoutWidth,
            height = S.ChatReplyLayoutHeight,
            padding = S.ChatReplyLayoutPadding,
        ),
        behavior = S.ChatReplyBehavior,
        motion = aiChatReplyMotion,
        accessibility = S.ChatReplyAccessibility,
        keyboard = S.ChatReplyKeyboard,
        placement = S.ChatReplyPlacement,
        usage = listOf(
            UsageTopic(S.ChatReplySentTitle, S.ChatReplySentGuide, UsageExamples.SentReplyExample),
            UsageTopic(S.ChatReplyPinTitle, S.ChatReplyPinGuide, UsageExamples.ReplyInFieldExample),
            UsageTopic(S.ChatReplyEditTitle, S.ChatReplyEditGuide, UsageExamples.EditWithReplyExample),
            UsageTopic(S.ChatReplyDirectTitle, S.ChatReplyDirectGuide, UsageExamples.ReplyActionsExample),
        ),
        requirements = listOf(
            WidgetRequirement("RPL-01", S.ChatReplyPinTitle, S.ChatReplyPlacement),
            WidgetRequirement("RPL-02", S.ChatReplyEditTitle, S.ChatReplyEditGuide),
            WidgetRequirement("RPL-03", S.ChatReplyDirectTitle, S.ChatReplyBehavior),
            WidgetRequirement("RPL-04", S.ChatReplyRule, S.ChatReplyCheck),
            WidgetRequirement("RPL-05", S.ChatReplySentTitle, S.ChatReplySentRule),
            WidgetRequirement("RPL-06", S.ChatReplyJumpTitle, S.ChatReplyJumpRule),
            WidgetRequirement("RPL-07", S.ChatReplyGeometryTitle, S.ChatReplyGeometryRule),
        ),
        api = listOf(
            ApiParameter("reference: MessageReference", S.ChatReplyApiReference),
            ApiParameter("modifier: Modifier = Modifier", S.ApiModifier, inOverview = false),
            ApiParameter("editing: Boolean = false", S.ChatReplyApiEditing),
            ApiParameter("onFollow: ((MessageReference) → Unit)? = null", S.ChatReplyApiFollow),
            ApiParameter("onRemove: (() → Unit)? = null", S.ChatReplyApiRemove),
        ),
        parts = listOf(
            ApiOverload("AuroraMessageReply", listOf(
                ApiParameter("reference: MessageReference", S.ChatReplyApiReference),
                ApiParameter("modifier: Modifier = Modifier", S.ApiModifier),
                ApiParameter("fromUser: Boolean = false", S.ChatReplyApiFromUser),
                ApiParameter("thumbnail: ChatFile? = null", S.ChatReplyApiThumb),
                ApiParameter("onFollow: ((MessageReference) → Unit)? = null", S.ChatReplyApiFollow),
            )),
        ),
        tokens = listOf(Token.Primary, Token.Surface, Token.Body, Token.Caption, Token.Gap, Token.Padding, Token.Fast),
    ),
)

private enum class Scene(val label: S) {
    Reply(S.ChatReplyStage), Edit(S.ChatReplyEditStage), EditReply(S.ChatReplyBothStage),
    Row(S.ChatReplyStandalone), Empty(S.ChatReplyOff), Sent(S.ChatReplySentStage),
}

private fun sample(scene: Scene, source: MessageReference, body: String): AgentChatState {
    val reply = source.takeIf { scene == Scene.Reply || scene == Scene.EditReply }
    val original = UserMessage("original", ChatDraft(body, replyTo = reply))
    val state = AgentChatState(ChatSnapshot("reply", messages = listOf(original),
        draft = ChatDraft(replyTo = reply), capabilities = ChatCapabilities(attachments = false)))
    if (scene == Scene.Edit || scene == Scene.EditReply) state.editMessage(original.id)
    return state
}

@Composable
private fun Example() {
    var name by rememberExampleValue<String?>("author", null)
    var content by rememberExampleValue<String?>("text", null)
    var row by rememberExampleValue("standalone", false)
    var sent by rememberExampleValue("sent", false)
    var fromUser by rememberExampleValue("fromUser", false)
    var follow by rememberExampleValue("onFollow", true)
    var remove by rememberExampleValue("onRemove", true)
    var editing by rememberExampleValue("editing", false)
    var shown by rememberExampleValue<ChatMessage?>("shown", null)
    val author = name ?: S.ChatReplySampleAuthor.text
    val text = content ?: S.ChatReplySampleBody.text
    val body = S.ChatReplySampleDraft.text
    val source = remember(text, author) { MessageReference("source", text, author, format = OutputKind.Text) }
    val start = remember(LocalExampleRevision.current) { sample(Scene.Reply, source, body) }
    var state by rememberExampleValue("editor", start)
    val draft = state.draft
    val scene = when {
        sent -> Scene.Sent
        row -> Scene.Row
        draft.editingId != null -> if (draft.replyTo != null) Scene.EditReply else Scene.Edit
        draft.replyTo != null -> Scene.Reply
        else -> Scene.Empty
    }
    // Only the sample's source follows the property editors. Never overwrite
    // a user's changes to the answer or restore a dismissed reference.
    LaunchedEffect(state, source, body) {
        val current = state.draft
        val original = state.snapshot.messages.first() as UserMessage
        val initial = if (original.content.replyTo == null) text else body
        val next = if (current.editingId != null && current.text == original.content.text && current.text != initial) {
            current.copy(text = initial, selection = androidx.compose.ui.text.TextRange(initial.length))
        } else current
        val updated = next.copy(replyTo = next.replyTo?.let { source })
        if (updated != current) state.editDraft(updated, record = false)
        state.updatePresentation(messages = state.snapshot.messages.map {
            if (it.id == original.id) original.copy(content = original.content.copy(
                text = initial, replyTo = original.content.replyTo?.let { source },
                selection = androidx.compose.ui.text.TextRange(initial.length),
            )) else it
        })
    }
    fun change(scene: Scene) {
        sent = scene == Scene.Sent
        row = scene == Scene.Row
        shown = null
        state = sample(scene, source, if (scene == Scene.Edit) text else body)
    }
    fun open(id: String?) {
        shown = if (id == "original") state.snapshot.messages.first()
            else if (sent && fromUser) UserMessage("source", ChatDraft(source.text), "14:07")
            else AgentMessage("source", source.text, "14:07")
    }
    StatePreview(
        scene, Scene.entries.map { it to it.label }, ::change,
        properties = {
            PropertyText("text", text) { content = it.replace(QuoteMarker, ' ') }
            PropertyText("author", author) { name = it }
            if (sent) {
                PropertyToggle("fromUser", fromUser) { fromUser = it }
                PropertyToggle("onFollow", follow) { follow = it }
            } else if (row) {
                PropertyToggle("editing", editing) { editing = it }
                PropertyToggle("onFollow", follow) { follow = it }
                PropertyToggle("onRemove", remove) { remove = it }
            }
        },
        code = { exampleCode(scene, source, draft, state.snapshot.messages.first().text, editing, follow, remove, fromUser, S.ChatPrevious.text) },
    ) {
        Column(Modifier.widthIn(max = 635.dp).fillMaxWidth().smoothContentSize(),
            verticalArrangement = Arrangement.spacedBy(8.dp)) {
            val message = shown
            when {
                message != null -> {
                    AuroraChatMessage(message)
                    AuroraButton(S.ChatPrevious.text, { shown = null })
                }
                sent -> AuroraMessageReply(source, fromUser = fromUser,
                    onFollow = if (follow) ({ open(it.sourceId) }) else null)
                row -> AuroraChatReply(
                    source, editing = editing,
                    onFollow = if (follow) ({ open(it.sourceId) }) else null,
                    onRemove = if (remove) ({ change(Scene.Empty) }) else null,
                )
                else -> AuroraPromptComposer(state, { action ->
                    when (action) {
                        is ChatAction.OpenSource -> open(action.id)
                        is ChatAction.Send -> {
                            state.delivery(action.turn.attempt)
                            state.receive(action.turn.attempt, 1, AgentMessage(action.turn.replyId, ""))
                            shown = UserMessage("sent", action.content, "14:08")
                        }
                        else -> Unit
                    }
                })
            }
        }
    }
}

private fun exampleCode(
    scene: Scene, source: MessageReference, draft: ChatDraft, body: String,
    editing: Boolean, follow: Boolean, remove: Boolean, fromUser: Boolean, back: String,
): String {
    val declaration = """val source = MessageReference("source", ${source.text.kotlinLiteral()},
    ${source.author?.kotlinLiteral() ?: "null"}, format = OutputKind.Text)"""
    if (scene == Scene.Sent) return """$declaration
var opened by remember { mutableStateOf(false) }
if (opened) {
    Column {
        AuroraChatMessage(${if (fromUser) """UserMessage("source", ChatDraft(source.text), "14:07")"""
            else """AgentMessage("source", source.text, "14:07")"""})
        AuroraButton(${back.kotlinLiteral()}, { opened = false })
    }
} else {
    AuroraMessageReply(source, fromUser = $fromUser,
        onFollow = ${if (follow) "{ opened = it.sourceId == source.sourceId }" else "null"},
    )
}"""
    if (scene == Scene.Row) return """$declaration
var visible by remember { mutableStateOf(true) }
var opened by remember { mutableStateOf<String?>(null) }
if (visible) AuroraChatReply(source, editing = $editing,
    onFollow = ${if (follow) "{ opened = it.sourceId }" else "null"},
    onRemove = ${if (remove) "{ visible = false }" else "null"},
)"""
    val link = if (draft.replyTo != null) "source" else "null"
    val edit = if (draft.editingId != null) "\"original\"" else "null"
    return """$declaration
val original = UserMessage("original", ChatDraft(${body.kotlinLiteral()}, replyTo = $link))
val state = remember {
    AgentChatState(ChatSnapshot("reply", messages = listOf(original),
        draft = ChatDraft(${draft.text.kotlinLiteral()}, replyTo = $link, editingId = $edit),
        capabilities = ChatCapabilities(attachments = false)))
}
AuroraPromptComposer(state, { action ->
    if (action is ChatAction.Send) {
        state.delivery(action.turn.attempt)
        state.receive(action.turn.attempt, 1, AgentMessage(action.turn.replyId, ""))
    }
})"""
}
