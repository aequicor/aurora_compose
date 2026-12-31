package ru.aequicor.chat

import androidx.compose.runtime.*
import ru.aequicor.uikit.components.ai_chat.items.AuroraModelOption

@Composable
internal fun ModelOptionExample() {
    val label = "Локальная модель"
    var selected by remember { mutableStateOf(false) }
    AuroraModelOption(name = label, selected = selected, onChoose = { selected = !selected }, enabled = true)
}

@Composable
internal fun ModelOptionAlternativeExample() {
    val label = "Управляемая модель"
    var selected by remember { mutableStateOf(true) }
    AuroraModelOption(name = label, selected = selected, onChoose = { selected = !selected }, enabled = false)
}
