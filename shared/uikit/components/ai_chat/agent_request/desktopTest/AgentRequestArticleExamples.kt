package ru.aequicor.chat

import androidx.compose.runtime.*
import ru.aequicor.uikit.components.ai_chat.*
import ru.aequicor.uikit.chat.*

@Composable
fun SummaryQuestion() {
    val request = AgentRequest(
        RequestKey("agent", "summary"),
        listOf(ChatQuestion("format", "Как оформить резюме?", listOf("Кратко", "Подробно"))),
    )
    val key = AnswerKey(request.key, "format")
    var draft by remember { mutableStateOf(AnswerDraft()) }
    AuroraAgentRequest(
        queue = RequestQueue(pending = listOf(request), answers = mapOf(key to draft)),
        onInteraction = { action ->
            when (action) {
                is AgentRequestInteraction.Choose -> draft = draft.copy(choices = setOf(action.option))
                is AgentRequestInteraction.Submit -> if (draft.choices.isNotEmpty()) {
                    draft = draft.copy(outcome = RequestOutcome.Accepted)
                }
                else -> Unit
            }
        },
    )
}

@Composable
fun RequestQuestionnaire() {
    val request = AgentRequest(RequestKey("agent", "report"), listOf(
        ChatQuestion("folder", "Какую папку использовать?"),
        ChatQuestion("format", "Какой формат выбрать?", listOf("Кратко", "Подробно"), required = false),
    ))
    val state = remember { AgentChatState("report").also { it.enqueue(request) } }
    AuroraAgentRequest(
        queue = state.requests,
        onInteraction = { action ->
            when (action) {
                is AgentRequestInteraction.Navigate -> state.goTo(action.step)
                is AgentRequestInteraction.Edit -> state.answer(action.key, action.text)
                is AgentRequestInteraction.Choose -> state.choose(action.key, action.option)
                is AgentRequestInteraction.Skip -> state.skip(action.key)
                is AgentRequestInteraction.Submit -> state.submit(action.decision)?.let { println(it) }
                is AgentRequestInteraction.CheckOutcome -> println(ChatAction.CheckAnswer(state.chatId, action.key))
            }
        },
    )
}

@Composable
fun PermissionRequest() {
    val request = AgentRequest(
        key = RequestKey("agent", "read-file"),
        permission = PermissionDetails(
            action = "Разрешить чтение файла?",
            target = "notes.md",
            scope = "Текущий сеанс",
            decisions = linkedMapOf("allow_once" to "Разрешить один раз", "deny" to "Отклонить"),
        ),
    )
    val later = AgentRequest(
        RequestKey("agent", "folder"),
        listOf(ChatQuestion("folder", "Какую папку использовать?")),
    )
    val state = remember {
        AgentChatState("permissions").also {
            it.enqueue(request)
            it.enqueue(later)
        }
    }
    AuroraAgentRequest(
        queue = state.requests,
        onInteraction = { action ->
            when (action) {
                is AgentRequestInteraction.Submit -> state.submit(action.decision)?.let { println(it) }
                is AgentRequestInteraction.CheckOutcome -> println(ChatAction.CheckAnswer(state.chatId, action.key))
                is AgentRequestInteraction.Edit -> state.answer(action.key, action.text)
                else -> Unit
            }
        },
    )
}
