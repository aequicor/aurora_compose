package ru.aequicor.specimens

import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.foundation.layout.width
import androidx.compose.ui.unit.dp
import ru.aequicor.uikit.components.ai_chat.TodoItem
import ru.aequicor.uikit.components.ai_chat.TodoStatus
import ru.aequicor.uikit.components.ai_chat.items.AuroraTodoItem

@Composable
fun ReadOnlyTaskRow() {
    AuroraTodoItem(TodoItem("build", "Собрать приложение"))
}

@Composable
fun ToggleTaskRow() {
    var task by remember { mutableStateOf(TodoItem("test", "Запустить тесты")) }
    AuroraTodoItem(task, onClick = { current ->
        val done = current.status == TodoStatus.Completed
        task = current.copy(status = if (done) TodoStatus.Pending else TodoStatus.Completed)
    })
}

@Composable
fun TaskFractionRow() {
    var known by remember { mutableStateOf(true) }
    AuroraTodoItem(
        item = TodoItem("check", "Проверить сборку", TodoStatus.InProgress,
            progress = if (known) .7f else null,
            detail = if (known) "70%" else "Ожидаем оценку"),
        onClick = { known = !known },
    )
}

@Composable
fun NarrowTaskRow() {
    AuroraTodoItem(
        TodoItem("device", "Проверить на устройстве", TodoStatus.Cancelled,
            detail = "Нет доступного устройства"),
        modifier = Modifier.width(240.dp),
    )
}
