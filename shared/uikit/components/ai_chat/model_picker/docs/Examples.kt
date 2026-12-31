package ru.aequicor.uikit.pages.ai_chat.model_picker

import androidx.compose.runtime.*
import ru.aequicor.uikit.components.ai_chat.AuroraModelPicker
import ru.aequicor.uikit.chat.*
import ru.aequicor.uikit.gallery.forCode
import ru.aequicor.uikit.tokens.AuroraStrings

@Composable
internal fun ModelChoiceExample() {
    val engine = AuroraStrings.ModelPickerDemoLocal.text
    val fast = AuroraStrings.ModelPickerDemoFast.text
    val deep = AuroraStrings.ModelPickerDemoDeep.text
    val engines = listOf(ChatEngine("local", engine, listOf(ChatModel("fast", fast), ChatModel("deep", deep))))
    var model by remember { mutableStateOf("fast") }.forCode("model")
    AuroraModelPicker(
        settings = ChatSettings(ChatConfiguration("local", model), engines, fixedEngine = true),
        onApply = { model = it.model },
    )
}

@Composable
internal fun ModelLevelChoiceExample() {
    val engine = AuroraStrings.ModelPickerDemoLocal.text
    val name = AuroraStrings.ModelPickerDemoFast.text
    val levels = listOf(AuroraStrings.ModelPickerDemoNormal.text, AuroraStrings.ModelPickerDemoAdvanced.text)
    val engines = listOf(ChatEngine("local", engine, listOf(ChatModel("fast", name, levels))))
    var index by remember { mutableIntStateOf(0) }.forCode("index")
    AuroraModelPicker(
        settings = ChatSettings(ChatConfiguration("local", "fast", levels[index]), engines),
        onApply = { choice -> index = levels.indexOfFirst { it == choice.reasoning }.coerceAtLeast(0) },
    )
}
