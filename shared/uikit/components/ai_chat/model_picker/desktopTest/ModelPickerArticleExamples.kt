package ru.aequicor.chat

import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.foundation.layout.width
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.delay
import ru.aequicor.uikit.components.ai_chat.AuroraModelPicker
import ru.aequicor.uikit.chat.*

@Composable
fun ModelSettings() {
    val levels = listOf("Стандартное", "Расширенное")
    val models = listOf(
        ChatModel("fast", "Быстрая", levels),
        ChatModel("deep", "Подробная", levels),
    )
    val engines = listOf(
        ChatEngine("local", "Локальный", models),
        ChatEngine("remote", "Удалённый", models),
    )
    var applied by remember { mutableStateOf(ChatConfiguration("local", "fast", levels.first())) }
    AuroraModelPicker(ChatSettings(applied, engines), onApply = { applied = it })
}

@Composable
fun FixedEngineWizardExample() {
    val models = listOf(
        ChatModel("small", "Базовая", provider = "Studio"),
        ChatModel("full", "Полная", provider = "Studio"),
    )
    val engines = listOf(ChatEngine("local", "Локальный", models))
    var applied by remember { mutableStateOf(ChatConfiguration("local", "small")) }
    AuroraModelPicker(
        settings = ChatSettings(applied, engines, fixedEngine = true),
        onApply = { applied = it },
        modifier = Modifier.width(320.dp),
    )
}

@Composable
fun ControlledModelSettings() {
    val engine = ChatEngine("local", "Локальный", listOf(
        ChatModel("quick", "Быстрая", listOf("Обычный", "Высокий")),
        ChatModel("full", "Подробная", listOf("Обычный", "Высокий")),
    ))
    var applied by remember { mutableStateOf(ChatConfiguration("local", "quick", "Обычный")) }
    var draft by remember { mutableStateOf(applied) }
    AuroraModelPicker(
        settings = ChatSettings(applied, listOf(engine)),
        onApply = { applied = it },
        draft = draft,
        onDraftChange = { draft = it },
        onDismiss = { draft = applied },
    )
}

@Composable
fun ModelSettingsTransport() {
    val engine = ChatEngine("local", "Локальный", listOf(
        ChatModel("fast", "Быстрая", listOf("Обычный", "Высокий")),
    ))
    var applied by remember { mutableStateOf(ChatConfiguration("local", "fast", "Обычный")) }
    var pending by remember { mutableStateOf<ChatConfiguration?>(null) }
    var error by remember { mutableStateOf<String?>("Не удалось загрузить параметры") }
    var failOnce by remember { mutableStateOf(true) }
    LaunchedEffect(pending) {
        val request = pending ?: return@LaunchedEffect
        delay(700)
        if (failOnce) {
            failOnce = false
            error = "Изменение отклонено"
        } else {
            applied = request
        }
        pending = null
    }
    AuroraModelPicker(
        settings = ChatSettings(applied, listOf(engine), pending = pending, error = error),
        onRetryLoad = { error = null },
        onApply = { error = null; pending = it },
    )
}
