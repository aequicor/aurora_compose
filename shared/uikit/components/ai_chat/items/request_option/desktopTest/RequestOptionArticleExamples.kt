package ru.aequicor.chat

import androidx.compose.runtime.*
import ru.aequicor.uikit.components.ai_chat.items.AuroraRequestOption

@Composable
internal fun RequestOptionExample() {
    val label = "Кратко"
    var selected by remember { mutableStateOf(false) }
    AuroraRequestOption(label = label, selected = selected, onSelect = { selected = !selected }, multiple = false)
}

@Composable
internal fun RequestOptionAlternativeExample() {
    val label = "Добавить ссылки"
    var selected by remember { mutableStateOf(true) }
    AuroraRequestOption(label = label, selected = selected, onSelect = { selected = !selected }, multiple = true)
}
