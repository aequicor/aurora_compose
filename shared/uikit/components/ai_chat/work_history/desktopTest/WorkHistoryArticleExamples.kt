package ru.aequicor.specimens

import androidx.compose.foundation.layout.Column
import androidx.compose.runtime.*
import ru.aequicor.uikit.chat.*
import ru.aequicor.uikit.components.AuroraButton
import ru.aequicor.uikit.components.ai_chat.*

@Composable
fun CompletedHistoryExample() {
    AuroraWorkHistory(listOf(
        WorkStep("lint", "Проверка стиля", WorkStatus.Completed, summary = "Ошибок нет"),
    ))
}

@Composable
fun ControlledHistoryExample() {
    var open by remember { mutableStateOf(false) }
    val steps = listOf(
        WorkStep("read", "Чтение проекта", WorkStatus.Completed),
        WorkStep("check", "Проверка сборки", WorkStatus.Running),
    )
    Column {
        AuroraWorkHistory(steps, title = "План", expanded = open, onExpandedChange = { open = it })
        AuroraButton(if (open) "Скрыть" else "Показать", { open = !open })
    }
}

@Composable
fun LiveHistoryExample() {
    var running by remember { mutableStateOf(true) }
    val status = if (running) WorkStatus.Running else WorkStatus.Completed
    val calls = listOf(ToolEvent("build", "Сборка", status, content = listOf(ToolContent.Text("Модули проверены"))))
    Column {
        AuroraWorkHistory(listOf(
            WorkStep("verify", "Проверки", status, calls, if (running) "Идёт сборка" else "Готово"),
        ))
        AuroraButton(if (running) "Завершить" else "Повторить", { running = !running })
    }
}

@Composable
fun NestedHistoryExample() {
    val check = ToolEvent("verify", "Запуск тестов", WorkStatus.Completed, ToolKind.Execute,
        content = listOf(ToolContent.Console("gradle check", "12 тестов пройдено")))
    AuroraWorkHistory(
        listOf(WorkStep("tests", "Тесты", WorkStatus.Completed,
            listOf(check, ToolEvent("lint", "Проверка стиля", WorkStatus.Completed)), "Успешно")),
        expanded = true,
    )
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
