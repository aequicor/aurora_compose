package ru.aequicor.specimens

import androidx.compose.foundation.layout.Column
import androidx.compose.runtime.*
import ru.aequicor.uikit.chat.*
import ru.aequicor.uikit.components.AuroraButton
import ru.aequicor.uikit.components.ai_chat.AuroraToolResult

@Composable
fun CommandOutputExample() {
    AuroraToolResult(ToolEvent(
        "test", "Проверка проекта", WorkStatus.Completed,
        details = "12 тестов пройдено", command = "gradle check", tool = ToolKind.Command,
    ))
}

@Composable
fun ControlledOutputExample() {
    var open by remember { mutableStateOf(false) }
    val event = ToolEvent("read", "README.md", WorkStatus.Completed,
        details = "**Сборка** прошла.", kind = OutputKind.Markdown, tool = ToolKind.Read)
    Column {
        AuroraToolResult(event, expanded = open, onExpandedChange = { open = it })
        AuroraButton(if (open) "Скрыть" else "Показать", { open = !open })
    }
}

@Composable
fun FileOutputExample() {
    val report = ChatFile("report", "tests.txt", "text/plain", bytes = "OK".encodeToByteArray())
    val event = ToolEvent("report-file", "Отчёт", WorkStatus.Completed,
        files = listOf(report), tool = ToolKind.File)
    AuroraToolResult(event, expanded = true)
}

@Composable
fun FailedDiffExample() {
    val change = ToolEvent("edit", "Settings.kt", WorkStatus.Failed,
        details = "- val retries = 1\n+ val retries = 3", kind = OutputKind.Diff, tool = ToolKind.Edit)
    AuroraToolResult(change, expanded = true)
}

@Composable
fun ReasoningResultExample() {
    var running by remember { mutableStateOf(true) }
    val thought = ToolEvent(
        "review", "Проверяю условия",
        if (running) WorkStatus.Running else WorkStatus.Completed,
        details = "Проверяю лимит.\nУточняю задержку.\nСравниваю результаты.\nГотово.",
        tool = ToolKind.Reasoning,
    )
    Column {
        AuroraToolResult(thought)
        AuroraButton(if (running) "Завершить" else "Повторить", { running = !running })
    }
}
