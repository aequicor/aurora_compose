package ru.aequicor.specimens

import androidx.compose.runtime.*
import androidx.compose.foundation.layout.height
import androidx.compose.ui.unit.dp
import ru.aequicor.uikit.chat.*
import ru.aequicor.uikit.components.ai_chat.*
import ru.aequicor.uikit.components.AuroraButton

@Composable
fun ReplyReadOnlySample() {
    AuroraChatReply(MessageReference("source", "Сборка готова"))
}

@Composable
fun PinnedReplySample() {
    val source = MessageReference("source", "У меня то все замечательно", "Лягушка")
    val state = remember {
        AgentChatState(ChatSnapshot("reply", draft = ChatDraft(replyTo = source),
            capabilities = ChatCapabilities(attachments = false)))
    }
    var reading by remember { mutableStateOf(false) }
    if (reading) {
        androidx.compose.foundation.layout.Column {
            AuroraChatMessage(AgentMessage("source", source.text))
            AuroraButton("Назад", { reading = false })
        }
    } else AuroraPromptComposer(state, { action ->
        when (action) {
            is ChatAction.OpenSource -> reading = action.id == source.sourceId
            is ChatAction.Send -> {
                state.delivery(action.turn.attempt)
                state.receive(action.turn.attempt, 1, AgentMessage(action.turn.replyId, "Получено"))
            }
            else -> Unit
        }
    })
}

@Composable
fun EditPinnedReplySample() {
    val state = remember {
        val source = MessageReference("agent", "Уточните срок", "Агент")
        val answer = UserMessage("sent", ChatDraft("В пятницу", replyTo = source))
        AgentChatState(ChatSnapshot("edit", listOf(answer),
            capabilities = ChatCapabilities(attachments = false))).apply {
            editMessage(answer.id)
        }
    }
    AuroraPromptComposer(state, { action ->
        if (action is ChatAction.Send) {
            state.delivery(action.turn.attempt)
            state.receive(action.turn.attempt, 1, AgentMessage(action.turn.replyId, "Принято"))
        }
    })
}

@Composable
fun ControlledReplySample() {
    val source = MessageReference("notes", "Список изменений", "Агент")
    var pinned by remember { mutableStateOf(true) }
    var opened by remember { mutableStateOf(false) }
    when {
        !pinned -> AuroraButton("Вернуть", { pinned = true })
        opened -> AuroraButton("Назад", { opened = false })
        else -> AuroraChatReply(
            reference = source,
            onFollow = { opened = it.sourceId == "notes" },
            onRemove = { pinned = false },
        )
    }
}

@Composable
fun SentSourceExample() {
    val source = MessageReference("agent-17", "Сборка прошла", "Агент")
    var opened by remember { mutableStateOf(false) }
    if (opened) {
        androidx.compose.foundation.layout.Column {
            AuroraChatMessage(AgentMessage("agent-17", source.text))
            AuroraButton("Вернуться к ответу", { opened = false })
        }
    } else {
        AuroraMessageReply(source, onFollow = { opened = it.sourceId == "agent-17" })
    }
}

@Composable
fun ReplyHistoryExample() {
    val source = AgentMessage("report", "Два теста готовы", "10:20")
    val reference = MessageReference(source.id, source.text, "Агент")
    val response = UserMessage("review", ChatDraft("Добавь статус в отчёт", replyTo = reference), "10:34")
    val state = remember {
        val checks = List(18) { AgentMessage("check-$it", "Проверка №${it + 1}") }
        AgentChatState(ChatSnapshot("report", listOf(source) + checks + response))
    }
    AuroraAgentChat(state, onAction = {}, modifier = androidx.compose.ui.Modifier.height(410.dp))
}
