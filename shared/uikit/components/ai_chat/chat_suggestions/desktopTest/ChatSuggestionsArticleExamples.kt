package ru.aequicor.specimens

import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.foundation.layout.width
import androidx.compose.ui.unit.dp
import ru.aequicor.uikit.components.ai_chat.*
import ru.aequicor.uikit.chat.*

@Composable
fun CommandPanelExample() {
    val items = listOf(
        CompletionItem("run", "/run", "Команды", CompletionAction.Custom("run")),
        CompletionItem("diff", "/diff", "Команды", CompletionAction.Custom("diff")),
    )
    var index by remember { mutableIntStateOf(0) }
    AuroraChatSuggestions(items, { index = items.indexOf(it) }, selectedIndex = index)
}

@Composable
fun GroupedPanelExample() {
    val ada = CompletionItem("ada", "Ада", "Люди", CompletionAction.Insert("Ада"))
    val profile = CompletionItem("ada", "Ада.md", "Файлы",
        CompletionAction.Attach(ChatFile("ada", "Ада.md", "text/markdown")))
    val alex = CompletionItem("alex", "Алекс", "Люди", CompletionAction.Insert("Алекс"))
    val input = listOf(ada, profile, ada.copy(title = "Повтор"), alex)
    val order = listOf(ada, alex, profile)
    var index by remember { mutableIntStateOf(1) }
    AuroraChatSuggestions(input, { index = order.indexOf(it) }, selectedIndex = index)
}

@Composable
fun SearchRetryPanelExample() {
    var failed by remember { mutableStateOf(true) }
    val link = CompletionItem("help", "Справка", "Ссылки",
        CompletionAction.Link("https://example.org/"), detail = "Открыть руководство")
    AuroraChatSuggestions(
        items = listOf(link),
        onChoose = { failed = true },
        failed = failed,
        onRetry = { failed = false },
    )
}

@Composable
fun MentionPanelExample() {
    val state = remember { AgentChatState("team") }
    val source = remember {
        CompletionSource(setOf('@')) { query ->
            listOf("Ада", "Алекс").filter { it.startsWith(query.term, true) }.map {
                CompletionItem(it, it, "Люди", CompletionAction.Insert(it))
            }
        }
    }
    AuroraPromptComposer(state, { action ->
        if (action is ChatAction.Send) state.receive(action.turn.attempt, 1, AgentMessage(action.turn.replyId))
    }, services = ChatServices(completions = listOf(source)))
}

@Composable
fun LongSuggestionPanelExample() {
    var index by remember { mutableIntStateOf(39) }
    val items = List(40) { CompletionItem("$it", "/$it", "Команды", CompletionAction.Custom("$it")) }
    AuroraChatSuggestions(items, { index = items.indexOf(it) }, Modifier.width(320.dp), selectedIndex = index)
}
