package ru.aequicor.chat

import androidx.compose.runtime.*
import ru.aequicor.uikit.components.ai_chat.MessageAction
import ru.aequicor.uikit.components.ai_chat.items.AuroraMessageActionItem

@Composable
internal fun MessageActionItemExample() {
    val label = "Сохранить"
    var selected by remember { mutableStateOf(false) }
    AuroraMessageActionItem(action = MessageAction(label, destructive = selected, choose = { selected = !selected }), message = true)
}

@Composable
internal fun MessageActionItemAlternativeExample() {
    val label = "Удалить"
    AuroraMessageActionItem(action = MessageAction(label, destructive = true, choose = {}), message = true)
}
