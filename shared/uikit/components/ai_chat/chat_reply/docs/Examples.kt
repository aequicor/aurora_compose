package ru.aequicor.uikit.pages.ai_chat.chat_reply

import androidx.compose.runtime.*
import ru.aequicor.uikit.chat.*
import ru.aequicor.uikit.components.AuroraButton
import ru.aequicor.uikit.components.ai_chat.*
import ru.aequicor.uikit.gallery.forCode
import ru.aequicor.uikit.tokens.AuroraStrings

@Composable
internal fun ReplyInFieldExample() {
    val author = AuroraStrings.ChatReplySampleAuthor.text
    val body = AuroraStrings.ChatReplySampleBody.text
    val reply = MessageReference("source", body, author, format = OutputKind.Text)
    var viewing by remember { mutableStateOf(false) }.forCode("viewing")
    val state = remember(author, body) {
        AgentChatState(ChatSnapshot("draft", draft = ChatDraft(replyTo = reply),
            capabilities = ChatCapabilities(attachments = false)))
    }
    if (viewing) AuroraChatReply(reply, onRemove = { viewing = false })
    else AuroraPromptComposer(state, { action ->
        if (action is ChatAction.OpenSource) viewing = true
        if (action is ChatAction.Send) {
            state.delivery(action.turn.attempt)
            state.receive(action.turn.attempt, 1, AgentMessage(action.turn.replyId, ""))
        }
    })
}

@Composable
internal fun EditWithReplyExample() {
    val author = AuroraStrings.ChatReplySampleAuthor.text
    val body = AuroraStrings.ChatReplySampleBody.text
    val answer = AuroraStrings.ChatReplySampleDraft.text
    val source = MessageReference("source", body, author)
    val sent = UserMessage("sent", ChatDraft(answer, replyTo = source))
    var opened by remember { mutableStateOf<String?>(null) }.forCode("opened")
    val state = remember(author, body, answer) {
        AgentChatState(ChatSnapshot("edit", listOf(sent), capabilities = ChatCapabilities(attachments = false)))
            .apply { editMessage(sent.id) }
    }
    if (opened != null) {
        val editing = opened == sent.id
        AuroraChatReply(if (editing) MessageReference(sent.id, answer) else source,
            editing = editing, onRemove = { opened = null })
    } else AuroraPromptComposer(state, { action ->
        if (action is ChatAction.OpenSource) opened = action.id
        if (action is ChatAction.Send) {
            state.delivery(action.turn.attempt)
            state.receive(action.turn.attempt, 1, AgentMessage(action.turn.replyId, ""))
        }
    })
}

@Composable
internal fun ReplyActionsExample() {
    val author = AuroraStrings.ChatReplySampleAuthor.text
    val body = AuroraStrings.ChatReplySampleBody.text
    val source = MessageReference("source", body, author)
    var present by remember { mutableStateOf(true) }.forCode("present")
    var opened by remember { mutableStateOf(false) }.forCode("opened")
    when {
        !present -> AuroraButton(AuroraStrings.ChatReplyReset.text, { present = true })
        opened -> AuroraButton(AuroraStrings.ChatPrevious.text, { opened = false })
        else -> AuroraChatReply(source, onFollow = { opened = it.sourceId == source.sourceId },
            onRemove = { present = false })
    }
}

@Composable
internal fun SentReplyExample() {
    val text = AuroraStrings.ChatMessageAnswer.text
    val author = AuroraStrings.ChatAgent.text
    val back = AuroraStrings.ChatReplySentBack.text
    val send = AuroraStrings.ChatSend.text
    val edit = AuroraStrings.ChatEdit.text
    var viewing by remember { mutableStateOf(false) }.forCode("viewing")
    var editing by remember { mutableStateOf(false) }.forCode("editing")
    val source = MessageReference("agent", text, author)
    androidx.compose.foundation.layout.Column {
        when {
            viewing -> {
                AuroraChatMessage(AgentMessage("agent", text, "14:07"))
                AuroraButton(back, { viewing = false })
            }
            editing -> {
                AuroraChatReply(source, onFollow = { viewing = true })
                AuroraButton(send, { editing = false })
            }
            else -> {
                AuroraMessageReply(source, onFollow = { viewing = true })
                AuroraButton(edit, { editing = true })
            }
        }
    }
}
