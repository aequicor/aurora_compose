package ru.aequicor.uikit.pages.ai_chat.items.request_option

import androidx.compose.runtime.*
import ru.aequicor.uikit.components.ai_chat.items.AuroraRequestOption
import ru.aequicor.uikit.tokens.AuroraStrings

@Composable
internal fun RequestOptionExample() {
    val label = AuroraStrings.AiRequestOptionSample.text
    var selected by remember { mutableStateOf(false) }
    AuroraRequestOption(label = label, selected = selected, onSelect = { selected = !selected }, multiple = false)
}

@Composable
internal fun RequestOptionAlternativeExample() {
    val label = AuroraStrings.AiRequestOptionExampleAlternate.text
    var selected by remember { mutableStateOf(true) }
    AuroraRequestOption(label = label, selected = selected, onSelect = { selected = !selected }, multiple = true)
}
