package ru.aequicor.specimens

import androidx.compose.runtime.*
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.width
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import ru.aequicor.uikit.components.AuroraButton
import ru.aequicor.uikit.components.ai_chat.items.AuroraThinking

@Composable
fun ThinkingPlanExample() {
    AuroraThinking(
        "Заметки уже загружены в приложение. Для текущего списка подойдёт локальная фильтрация " +
            "с обновлением при вводе. Обработку запроса вынесу в небольшую функцию, чтобы отдельно " +
            "проверить крайние случаи.",
        Modifier.width(320.dp),
    )
}

@Composable
fun ControlledThinkingExample() {
    var open by remember { mutableStateOf(false) }
    AuroraThinking(
        text = "Проверяю **поиск**.\nСохраняю сортировку.\nПроверяю пустую папку.",
        title = "Thinking · Проверка",
        expanded = open,
        onExpandedChange = { open = it },
    )
}

@Composable
fun StreamingThinkingExample() {
    var streaming by remember { mutableStateOf(true) }
    val start = "Поиск сохраняет выбранный порядок заметок."
    Column {
        AuroraThinking(
            text = if (streaming) start else start + " Пустая папка и отсутствие совпадений теперь различаются.",
            title = "Thinking · Итог проверки",
            streaming = streaming,
        )
        AuroraButton(if (streaming) "Завершить" else "Повторить", { streaming = !streaming })
    }
}
