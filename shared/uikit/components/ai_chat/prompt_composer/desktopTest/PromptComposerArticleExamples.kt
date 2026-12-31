package ru.aequicor.specimens

import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.foundation.layout.width
import androidx.compose.ui.unit.dp
import ru.aequicor.uikit.components.ai_chat.*
import ru.aequicor.uikit.chat.*

@Composable
fun LocalPromptExample() {
    val state = remember { AgentChatState("notes") }
    AuroraPromptComposer(state, { event ->
        if (event is ChatAction.Send) {
            val turn = event.turn
            state.delivery(turn.attempt)
            state.receive(turn.attempt, 1, AgentMessage(turn.replyId))
        }
    })
}

@Composable
fun StoppablePromptExample() {
    val state = remember { AgentChatState(ChatSnapshot("job", draft = ChatDraft("Проверь план"))) }
    AuroraPromptComposer(state, { action ->
        when (action) {
            is ChatAction.Send -> state.delivery(action.turn.attempt)
            is ChatAction.Stop -> {
                val reply = requireNotNull(state.snapshot.turn).replyId
                state.receive(action.attempt, 1, AgentMessage(reply, status = ReplyStatus.Stopped))
            }
            else -> Unit
        }
    })
}

@Composable
fun PeoplePromptExample() {
    val state = remember { AgentChatState("team") }
    val people = remember {
        CompletionSource(setOf('@')) { query ->
            listOf("Анна", "Ася").filter { it.startsWith(query.term, true) }.map {
                CompletionItem(it, it, "Команда", CompletionAction.Insert(it))
            }
        }
    }
    AuroraPromptComposer(state, { event ->
        if (event is ChatAction.Send) state.receive(event.turn.attempt, 1, AgentMessage(event.turn.replyId))
    }, services = ChatServices(completions = listOf(people)))
}

@Composable
fun FilePromptExample() {
    val state = remember { AgentChatState("review") }
    val access = ChatFileAccess(pick = {
        listOf(ChatFile("doc", "report.md", "text/markdown", "# Итоги".encodeToByteArray()))
    })
    AuroraPromptComposer(state, { event ->
        if (event is ChatAction.Send) state.receive(event.turn.attempt, 1, AgentMessage(event.turn.replyId))
    }, Modifier.width(320.dp), ChatServices(files = access))
}

@Composable
fun QuotedPromptExample() {
    val state = remember {
        AgentChatState("review").also {
            it.addQuote(MessageReference("report", "Сборка готова", "Alex"))
            val draft = it.draft
            it.editDraft(draft.replace(draft.selection, "\nПроверь **тесты**.\nСверь `README`."))
        }
    }
    AuroraPromptComposer(state, { action ->
        if (action is ChatAction.Send) {
            state.receive(action.turn.attempt, 1, AgentMessage(action.turn.replyId))
        }
    })
}

@Composable
fun TwoSourcesInDraft() {
    val state = remember {
        val sources = listOf(
            MessageReference("a", "Тесты", format = OutputKind.Text),
            MessageReference("b", "Сборка", format = OutputKind.Text),
        )
        val draft = ChatDraft(
            "Проверка релиза\r\n$QuoteMarker\r\n$QuoteMarker\r\nОсталось проверить",
            quotes = sources,
        )
        AgentChatState(ChatSnapshot("pair", draft = draft,
            capabilities = ChatCapabilities(attachments = false)))
    }
    AuroraPromptComposer(state, {})
}
