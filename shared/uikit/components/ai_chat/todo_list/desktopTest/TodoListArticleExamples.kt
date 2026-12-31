package ru.aequicor.specimens

import androidx.compose.runtime.*
import androidx.compose.foundation.layout.Column
import androidx.compose.ui.unit.dp
import ru.aequicor.uikit.components.AuroraButton
import ru.aequicor.uikit.components.ai_chat.*

@Composable
fun TodoExample() {
    TodoList("План", listOf(TodoItem("review", "Проверить результат")))
}

@Composable
fun TodoProgressExample() {
    var done by remember { mutableStateOf(false) }
    val status = if (done) TodoStatus.Completed else TodoStatus.InProgress
    Column {
        AuroraButton(if (done) "Вернуть в работу" else "Завершить", { done = !done })
        TodoList(
            title = "Публикация",
            items = listOf(
                TodoItem("draft", "Подготовить текст", TodoStatus.Completed),
                TodoItem("send", "Проверить ссылки", status, progress = 0.5f),
            ),
            collapseOnComplete = true,
            maxHeight = 152.dp,
        )
    }
}

@Composable
fun TodoEmptyExample() {
    TodoList("Входящие", emptyList(), initiallyOpen = false)
}

@Composable
fun TodoIconExample() {
    Column {
        TodoStatusIcon(TodoStatus.InProgress, null)
        TodoStatusIcon(TodoStatus.InProgress, 0.7f)
        TodoStatusIcon(TodoStatus.Cancelled, null)
    }
}
