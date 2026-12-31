package ru.aequicor.specimens

import androidx.compose.foundation.layout.Column
import androidx.compose.runtime.*
import ru.aequicor.uikit.components.ai_chat.*
import ru.aequicor.uikit.chat.*
import ru.aequicor.uikit.components.AuroraButton

@Composable
fun QuoteInPromptExample() {
    val state = remember {
        val origin = AgentMessage("check", "Тесты пройдены", "14:07")
        val quote = MessageReference(origin.id, origin.text, "Агент")
        val draft = ChatDraft(
            "Проверка релиза\n$QuoteMarker\nОсталось проверить **Android**.",
            quotes = listOf(quote),
        )
        AgentChatState(ChatSnapshot("release", listOf(origin), draft))
    }
    var showingSource by remember { mutableStateOf(false) }
    if (showingSource) {
        Column {
            AuroraChatMessage(state.snapshot.messages.first())
            AuroraButton("Назад", { showingSource = false })
        }
    } else {
        AuroraPromptComposer(state, { action ->
            when (action) {
                is ChatAction.OpenSource -> showingSource = true
                is ChatAction.Send -> state.receive(
                    action.turn.attempt, 1, AgentMessage(action.turn.replyId, "Принято"),
                )
                else -> Unit
            }
        })
    }
}

@Composable
fun ReplyQuote() {
    AuroraChatReference(MessageReference("answer", "Все тесты прошли.", "Агент"))
}

@Composable
fun LongQuoteExample() {
    val quote = MessageReference("build", "Сборка\nAndroid\nDesktop\nWeb", format = OutputKind.Text)
    AuroraChatReference(quote)
}

@Composable
fun ControlledQuoteExample() {
    val quote = MessageReference("build", "Сборка\nAndroid\nDesktop\nWeb", format = OutputKind.Text)
    var open by remember { mutableStateOf(true) }
    AuroraChatReference(quote, expanded = open, onExpandedChange = { open = it })
}

@Composable
fun FollowQuoteExample() {
    val reply = AgentMessage("answer", "Все тесты прошли.", "14:07")
    var viewing by remember { mutableStateOf(false) }
    Column {
        if (viewing) {
            AuroraChatMessage(reply)
            AuroraButton("Назад", { viewing = false })
        } else {
            AuroraChatReference(
                MessageReference(reply.id, reply.text, "Агент"),
                onFollow = { viewing = it.sourceId == reply.id },
            )
        }
    }
}

@Composable
fun RemoveQuoteExample() {
    var present by remember { mutableStateOf(true) }
    if (present) {
        AuroraChatReference(
            MessageReference(null, "Запусти тесты", "Вы"),
            outgoing = true,
            selected = true,
            onRemove = { present = false },
        )
    } else AuroraButton("Восстановить", { present = true })
}
