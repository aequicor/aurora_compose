package ru.aequicor.uikit.pages.ai_chat.items.model_option

import androidx.compose.runtime.*
import ru.aequicor.uikit.components.ai_chat.items.AuroraModelOption
import ru.aequicor.uikit.tokens.AuroraStrings

@Composable
internal fun ModelOptionExample() {
    val label = AuroraStrings.AiModelOptionSample.text
    var selected by remember { mutableStateOf(false) }
    AuroraModelOption(name = label, selected = selected, onChoose = { selected = !selected }, enabled = true)
}

@Composable
internal fun ModelOptionAlternativeExample() {
    val label = AuroraStrings.AiModelOptionExampleAlternate.text
    var selected by remember { mutableStateOf(true) }
    AuroraModelOption(name = label, selected = selected, onChoose = { selected = !selected }, enabled = false)
}
