package ru.aequicor.specimens

import androidx.compose.foundation.layout.Column
import androidx.compose.runtime.*
import ru.aequicor.uikit.chat.*
import ru.aequicor.uikit.components.AuroraButton
import ru.aequicor.uikit.components.ai_chat.*

@Composable
fun CompletedHistoryExample() {
    val message = workMessage("history", listOf(
        WorkEntry.Item(ToolEvent("lint", "Проверка стиля", WorkStatus.Completed,
            content = listOf(ToolContent.Text("Ошибок нет")))),
    ))
    AuroraWorkHistory(message.steps)
}

@Composable
fun ControlledHistoryExample() {
    var open by remember { mutableStateOf(false) }
    val message = workMessage("history", listOf(
        WorkEntry.Item(ToolEvent("read", "Чтение проекта", WorkStatus.Completed)),
        WorkEntry.Text("summary", "Проект прочитан."),
        WorkEntry.Item(ToolEvent("check", "Проверка сборки", WorkStatus.Running)),
    ), ReplyStatus.Running)
    Column {
        AuroraWorkHistory(message.steps, title = "План", expanded = open, onExpandedChange = { open = it })
        AuroraButton(if (open) "Скрыть" else "Показать", { open = !open })
    }
}

@Composable
fun LiveHistoryExample() {
    var running by remember { mutableStateOf(true) }
    val status = if (running) WorkStatus.Running else WorkStatus.Completed
    val call = ToolEvent("build", "Сборка", status, content = listOf(ToolContent.Text("Модули проверены")))
    val message = workMessage("history", listOf(WorkEntry.Item(call, "Проверки")),
        if (running) ReplyStatus.Running else ReplyStatus.Completed)
    Column {
        AuroraWorkHistory(message.steps)
        AuroraButton(if (running) "Завершить" else "Повторить", { running = !running })
    }
}

@Composable
fun NestedHistoryExample() {
    val check = ToolEvent("verify", "Запуск тестов", WorkStatus.Completed, ToolKind.Execute,
        content = listOf(ToolContent.Console("gradle check", "12 тестов пройдено")))
    val message = workMessage("history", listOf(
        WorkEntry.Item(check, "Тесты"),
        WorkEntry.Item(ToolEvent("lint", "Проверка стиля", WorkStatus.Completed)),
        WorkEntry.Text("summary", "Успешно"),
        WorkEntry.Text("answer", "Отчёт готов."),
    ))
    AuroraWorkHistoryWithAnswer(message, expanded = true)
}

@Composable
fun OrderedHistoryExample() {
    val done = WorkStatus.Completed
    val entries = listOf(
        WorkEntry.Item(ToolEvent("plan", "Thinking", done, ToolKind.Think,
            content = listOf(ToolContent.Text("Нужно проверить сборку")))),
        WorkEntry.Item(ToolEvent("read", "Открыть журнал", done, content = listOf(ToolContent.Text("12 тестов"))), "Проверка сборки"),
        WorkEntry.Text("report", "Все тесты прошли."),
        WorkEntry.Item(ToolEvent("save", "Сохранить отчёт", done, content = listOf(ToolContent.Text("report.txt")))),
        WorkEntry.Text("answer", "Отчёт готов."),
    )
    AuroraWorkHistoryWithAnswer(message = workMessage("reply", entries), expanded = true)
}
