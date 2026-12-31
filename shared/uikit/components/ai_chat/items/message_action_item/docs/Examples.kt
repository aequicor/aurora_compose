package ru.aequicor.uikit.pages.ai_chat.items.message_action_item

import androidx.compose.runtime.*
import ru.aequicor.uikit.components.ai_chat.MessageAction
import ru.aequicor.uikit.components.ai_chat.items.AuroraMessageActionItem
import ru.aequicor.uikit.tokens.AuroraStrings

@Composable
internal fun MessageActionItemExample() {
    val label = AuroraStrings.AiMessageActionItemSample.text
    var selected by remember { mutableStateOf(false) }
    AuroraMessageActionItem(action = MessageAction(label, destructive = selected, choose = { selected = !selected }), message = true)
}

@Composable
internal fun MessageActionItemAlternativeExample() {
    val label = AuroraStrings.AiMessageActionItemExampleAlternate.text
    AuroraMessageActionItem(action = MessageAction(label, destructive = true, choose = {}), message = true)
}
