package ru.aequicor.specimens

import androidx.compose.foundation.layout.Column
import androidx.compose.runtime.*
import ru.aequicor.uikit.chat.*
import ru.aequicor.uikit.components.AuroraButton
import ru.aequicor.uikit.components.ai_chat.items.AuroraWorkStep

@Composable
fun WorkStepSummaryExample() {
    AuroraWorkStep(WorkStep("review", "Проверка сборки", WorkStatus.Completed, summary = "Ошибок нет"))
}

@Composable
fun WorkStepOutputExample() {
    val call = ToolEvent("read", "README.md", WorkStatus.Completed, ToolKind.Read,
        content = listOf(ToolContent.Text("Сборка готова")))
    AuroraWorkStep(WorkStep("inputs", "Чтение проекта", WorkStatus.Completed, listOf(call)))
}

@Composable
fun WorkStepCompletionExample() {
    var running by remember { mutableStateOf(true) }
    val status = if (running) WorkStatus.Running else WorkStatus.Completed
    val call = ToolEvent("build", "gradle check", status, ToolKind.Execute,
        content = listOf(ToolContent.Console("gradle check", "12 тестов пройдено")))
    val result = if (running) null else "Проверка завершена"
    Column {
        AuroraWorkStep(WorkStep("tests", "Запуск тестов", status, listOf(call), result))
        AuroraButton(if (running) "Завершить" else "Повторить", { running = !running })
    }
}

@Composable
fun WorkStepNestedStreamExample() {
    var streaming by remember { mutableStateOf(true) }
    val thought = ToolEvent("plan", "План проверки", if (streaming) WorkStatus.Running else WorkStatus.Completed, ToolKind.Think,
        content = listOf(ToolContent.Markdown(if (streaming) "Проверяю поиск" else "Проверяю поиск и **порядок заметок**.")))
    val check = ToolEvent("check", "Сортировка", WorkStatus.Completed, content = listOf(ToolContent.Text("Порядок сохранён")))
    Column {
        AuroraWorkStep(WorkStep("review", "Проверка", WorkStatus.Running, listOf(thought, check)))
        AuroraButton(if (streaming) "Готово" else "Повторить", { streaming = !streaming })
    }
}

@Composable
fun ControlledWorkStepExample() {
    var open by remember { mutableStateOf(false) }
    val call = ToolEvent("verify", "Сравнение", WorkStatus.Completed, content = listOf(ToolContent.Text("Отличий нет")))
    val step = WorkStep("audit", "Сравнение результатов\nна двух платформах",
        WorkStatus.Completed, listOf(call), summary = "Готово")
    Column {
        AuroraWorkStep(step, expanded = open, onExpandedChange = { open = it })
        AuroraButton(if (open) "Скрыть" else "Показать", { open = !open })
    }
}
