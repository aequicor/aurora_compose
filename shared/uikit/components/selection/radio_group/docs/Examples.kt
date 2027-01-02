package ru.aequicor.uikit.pages.selection.radio_group

import androidx.compose.runtime.*
import ru.aequicor.uikit.components.selection.AuroraRadioGroup
import ru.aequicor.uikit.gallery.forCode
import ru.aequicor.uikit.tokens.AuroraStrings

@Composable
internal fun RadioGroupExample() {
    var selected by remember { mutableStateOf<Int?>(0) }.forCode("selected")
    val options = listOf("PDF", "SVG", "PNG")
    AuroraRadioGroup(AuroraStrings.ChoicePrompt.text, options, selected, { selected = it })
}

@Composable
internal fun RadioGroupAlternativeExample() {
    var selected by remember { mutableStateOf<Int?>(0) }.forCode("selected")
    val options = listOf("PDF", "SVG", "PNG")
    AuroraRadioGroup(AuroraStrings.ChoicePrompt.text, options, selected, { selected = it }, disabledIndices = setOf(1))
}
