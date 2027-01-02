package ru.aequicor.uikit.pages.select

import androidx.compose.runtime.*
import ru.aequicor.uikit.components.dropdown.AuroraSelect
import ru.aequicor.uikit.gallery.forCode
import ru.aequicor.uikit.tokens.AuroraStrings

@Composable
internal fun SelectExample() {
    var selected by remember { mutableStateOf<Int?>(0) }.forCode("selected")
    val options = listOf("PDF", "SVG", "PNG")
    AuroraSelect(options, selected, { selected = it }, AuroraStrings.ChoicePrompt.text)
}

@Composable
internal fun SelectAlternativeExample() {
    var selected by remember { mutableStateOf<Int?>(0) }.forCode("selected")
    val options = listOf("PDF", "SVG", "PNG")
    AuroraSelect(options, selected, { selected = it }, AuroraStrings.ChoicePrompt.text, disabledIndices = setOf(1))
}
