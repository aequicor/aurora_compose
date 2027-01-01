package ru.aequicor.specimens

import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.foundation.layout.fillMaxSize
import kotlinx.coroutines.delay
import kotlin.time.Duration
import ru.aequicor.uikit.chat.*
import ru.aequicor.uikit.components.ai_chat.WorkEntry
import ru.aequicor.uikit.components.ai_chat.workMessage
import ru.aequicor.uikit.theme.*
import ru.aequicor.uikit.tokens.AuroraMotion

@Composable
fun AgentExample() {
    val state = remember { AgentChatState("notes") }
    AuroraAgentChat(state, { action ->
        if (action is ChatAction.Send) {
            val turn = action.turn
            state.delivery(turn.attempt)
            state.receive(turn.attempt, 1, AgentMessage(turn.replyId, "Принято"))
        }
    }, header = ChatHeader(project = "Heartbeat-v2", title = "План релиза", contextPercent = 20))
}

@Composable
fun HistoryExample() {
    val state = remember {
        val reply = workMessage("reply", listOf(
            WorkEntry.Item(ToolEvent("review", "article.md", WorkStatus.Completed, ToolKind.Read,
                content = listOf(ToolContent.Text("Файл открыт"))), "Проверка"),
            WorkEntry.Item(ToolEvent("thought", "Размышления", WorkStatus.Completed, ToolKind.Think,
                content = listOf(ToolContent.Markdown("Сверяю **заголовок** и ссылки. Проверяю подписи. Уточняю формулировки.")))),
            WorkEntry.Text("answer", "Готово."),
        ), time = "14:06")
        AgentChatState(ChatSnapshot("review", listOf(
            UserMessage("question", ChatDraft("Всё готово?"), "14:02"),
            reply.copy(promptId = "question"),
        )))
    }
    AuroraAgentChat(state, {}, Modifier.fillMaxSize())
}

@Composable
fun QuoteExample() {
    val state = remember {
        val source = AgentMessage("source", "Готов **первый** раздел.")
        val quote = MessageReference(source.id, "**первый**", "Агент")
        val draft = ChatDraft("Сверим раздел\n").quote(quote)
        AgentChatState(ChatSnapshot("edit", listOf(source), draft))
    }
    AuroraAgentChat(state, {})
}

@Composable
fun StreamExample() {
    val turn = remember { ChatTurn(ChatAttempt("stream", 1), "ask", "reply") }
    val state = remember {
        AgentChatState(ChatSnapshot("stream", listOf(
            UserMessage("ask", ChatDraft("Что осталось?")),
            AgentMessage("reply", status = ReplyStatus.Running, interim = "Проверяю ссылки"),
        ), turn = turn))
    }
    LaunchedEffect(state) {
        delay(480)
        state.receive(turn.attempt, 1, AgentMessage("reply", "План **готов**.",
            status = ReplyStatus.Running))
        delay(480)
        state.receive(turn.attempt, 2, AgentMessage("reply", "План **готов**. Осталось ревью."))
    }
    AuroraAgentChat(state, { action ->
        if (action is ChatAction.Stop) {
            state.receive(action.attempt, 3, AgentMessage("reply", status = ReplyStatus.Stopped))
        }
    })
}

@Composable
fun EditorServicesExample() {
    val source = remember {
        CompletionSource(setOf('@', '/')) { query ->
            listOf(CompletionItem("doc", "Документ", "Ссылки",
                CompletionAction.Insert("${query.trigger}документ ")))
        }
    }
    val state = remember { AgentChatState(ChatSnapshot("hints", draft = ChatDraft("@"))) }
    AuroraAgentChat(state, {}, services = ChatServices(completions = listOf(source)))
}

@Composable
fun DiagramExample(renderer: DiagramRenderer? = null) {
    val document = "```mermaid\nflowchart LR\nA --> B\n```"
    val state = remember {
        AgentChatState(ChatSnapshot("diagram", listOf(AgentMessage("graph", document))))
    }
    AuroraAgentChat(state, {}, services = ChatServices(diagrams = renderer))
}

@Composable
fun FilesExample() {
    val files = rememberChatFileAccess()
    val state = remember {
        val rules = ChatCapabilities(maxFileBytes = 1_000_000, attachmentOnly = true)
        AgentChatState(ChatSnapshot("files", capabilities = rules)).apply {
            attach(ChatFile("doc", "note.md", "text/markdown", "# План".encodeToByteArray()))
        }
    }
    AuroraAgentChat(state, {}, services = ChatServices(files = files))
}

@Composable
fun RequestExample() {
    val state = remember {
        AgentChatState("questions").apply {
            enqueue(AgentRequest(RequestKey("editor", "lang"),
                questions = listOf(ChatQuestion("language", "Какой язык?", listOf("RU", "EN")))))
            enqueue(AgentRequest(RequestKey("editor", "write"),
                permission = PermissionDetails("Обновить файл", target = "note.md",
                    decisions = mapOf("allow" to "Разрешить", "deny" to "Отклонить"))))
        }
    }
    AuroraAgentChat(state, { action ->
        if (action is ChatAction.Submit) {
            val replies = action.answers.associate { it.key to AnswerResult(RequestOutcome.Accepted) }
            state.receipt(action.attempt, replies)
        }
    })
}

@Composable
fun SettingsExample() {
    val state = remember {
        val settings = ChatSettings(
            applied = ChatConfiguration("local", "small"),
            engines = listOf(ChatEngine("local", "Локально", listOf(
                ChatModel("small", "Малая"), ChatModel("large", "Большая"),
            ))),
            fixedEngine = true,
        )
        AgentChatState(ChatSnapshot("settings", settings = settings))
    }
    AuroraAgentChat(state, { action ->
        if (action is ChatAction.ApplySettings) state.settingsApplied(action.attempt)
    })
}

@Composable
fun SubagentExample() {
    val state = remember {
        val child = ChatSubagent("sub", "Проверка ссылок", WorkStatus.Completed,
            history = listOf(AgentMessage("status", "Все адреса доступны.")))
        val result = workMessage("answer", listOf(
            WorkEntry.Item(ToolEvent("step", "Чтение ссылок", WorkStatus.Completed, subagentId = child.id), "Проверка"),
            WorkEntry.Text("result", "Ссылки проверены."),
        ))
        AgentChatState(ChatSnapshot("main", listOf(result), subagents = listOf(child)))
    }
    AuroraAgentChat(state, {})
}

@Composable
fun ReducedExample() {
    val off = AuroraMotion(fast = Duration.ZERO, normal = Duration.ZERO, slow = Duration.ZERO)
    AuroraTheme(ThemeMode.AuroraDark, motion = off, palette = AuroraPalette.Monochrome) {
        HistoryExample()
    }
}

@Composable
fun HostedAgentExample(
    snapshot: ChatSnapshot,
    onDraftChange: (ChatDraft) -> Unit,
    onAction: (ChatAction) -> Unit,
) {
    val state = rememberHostedAgentChatState(snapshot, onDraftChange)
    AuroraAgentChat(
        state = state,
        onAction = onAction,
        modifier = Modifier.fillMaxSize(),
        slots = ChatSlots(
            inputLabel = "Сообщение агенту",
            attachmentImporting = snapshot.draft.files.any { it.progress != null },
        ),
    )
}
