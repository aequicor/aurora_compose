package ru.aequicor.specimens

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import ru.aequicor.uikit.chat.*
import ru.aequicor.uikit.components.AuroraButton
import ru.aequicor.uikit.components.ai_chat.auroraToolResult

@Composable
fun CommandOutputExample() {
    var open by remember { mutableStateOf(false) }
    val event = ToolEvent(
        "test", "Проверка проекта", WorkStatus.Completed, ToolKind.Execute,
        listOf(ToolContent.Console("gradle check", "12 тестов пройдено", "/project", 0)),
    )
    LazyColumn(Modifier.heightIn(max = 360.dp)) {
        auroraToolResult(event, open, { open = it })
    }
}

@Composable
fun ControlledOutputExample() {
    var open by remember { mutableStateOf(false) }
    val event = ToolEvent("mode", "Планирование → Выполнение", WorkStatus.Completed,
        ToolKind.SwitchMode, listOf(ToolContent.Markdown("Выбран режим **Выполнение**.")))
    Column {
        AuroraButton(if (open) "Скрыть" else "Показать", { open = !open })
        LazyColumn(Modifier.heightIn(max = 360.dp)) {
            auroraToolResult(event, open, { open = it })
        }
    }
}

@Composable
fun FileOutputExample() {
    var open by remember { mutableStateOf(true) }
    val file = ChatFile("report", "tests.txt", "text/plain", bytes = "OK".encodeToByteArray())
    val event = ToolEvent("report-file", "Отчёт", WorkStatus.Completed, ToolKind.Other, listOf(
        ToolContent.Markdown("**Проверка завершена**"),
        ToolContent.File(file),
        ToolContent.Text("Ошибок нет."),
    ))
    LazyColumn(Modifier.heightIn(max = 360.dp)) {
        auroraToolResult(event, open, { open = it })
    }
}

@Composable
fun FailedDiffExample() {
    var open by remember { mutableStateOf(true) }
    val change = ToolEvent("edit", "Settings.kt", WorkStatus.Failed, ToolKind.Edit,
        listOf(ToolContent.Diff("- val retries = 1\n+ val retries = 3", "Settings.kt")))
    LazyColumn(Modifier.heightIn(max = 360.dp)) {
        auroraToolResult(change, open, { open = it })
    }
}

@Composable
fun ReasoningResultExample() {
    var open by remember { mutableStateOf(false) }
    var running by remember { mutableStateOf(true) }
    val thought = ToolEvent(
        "review", "Проверяю условия",
        if (running) WorkStatus.Running else WorkStatus.Completed,
        ToolKind.Think,
        listOf(ToolContent.Text("Проверяю лимит.\nУточняю задержку.\nСравниваю результаты.\nГотово.")),
    )
    Column {
        AuroraButton(if (running) "Завершить" else "Повторить", { running = !running })
        LazyColumn(Modifier.heightIn(max = 360.dp)) {
            auroraToolResult(thought, open, { open = it })
        }
    }
}
