package ru.aequicor.uikit.pages.selection.switch

import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import ru.aequicor.uikit.components.selection.AuroraSwitch
import ru.aequicor.uikit.gallery.forCode
import ru.aequicor.uikit.tokens.AuroraStrings

@Composable
internal fun SwitchSettingExample() {
    var checked by remember { mutableStateOf(false) }.forCode("checked")
    AuroraSwitch(AuroraStrings.SwitchSample.text, checked, { checked = it })
}

@Composable
internal fun SwitchUnnamedExample() {
    var checked by remember { mutableStateOf(true) }.forCode("checked")
    val name = AuroraStrings.SwitchSample.text
    AuroraSwitch("", checked, { checked = it }, Modifier.semantics { contentDescription = name })
}
