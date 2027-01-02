package ru.aequicor.uikit.pages.divider

import androidx.compose.foundation.layout.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import ru.aequicor.uikit.components.*
import ru.aequicor.uikit.components.selection.AuroraSwitch
import ru.aequicor.uikit.gallery.forCode
import ru.aequicor.uikit.tokens.AuroraStrings

@Composable
internal fun DividerBasicExample() {
    Column(Modifier.widthIn(max = 340.dp), verticalArrangement = Arrangement.spacedBy(12.dp),
        horizontalAlignment = Alignment.CenterHorizontally) {
        var caption by remember { mutableStateOf(true) }.forCode("caption")
        AuroraDivider(if (caption) AuroraStrings.RuleSample.text else "")
        AuroraSwitch(AuroraStrings.Caption.text, caption, { caption = it })
    }
}

@Composable
internal fun DividerVariantExample() {
    Column(Modifier.widthIn(max = 340.dp), verticalArrangement = Arrangement.spacedBy(12.dp),
        horizontalAlignment = Alignment.CenterHorizontally) {
        var dashed by remember { mutableStateOf(true) }.forCode("dashed")
        AuroraDivider(dashed = dashed)
        AuroraSwitch(AuroraStrings.RuleDashed.text, dashed, { dashed = it })
    }
}
