package ru.aequicor.uikit.pages.progress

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
internal fun ProgressBasicExample() {
    Column(Modifier.widthIn(max = 340.dp), verticalArrangement = Arrangement.spacedBy(12.dp),
        horizontalAlignment = Alignment.CenterHorizontally) {
        var percent by remember { mutableStateOf(25) }.forCode("percent")
        AuroraProgress(AuroraStrings.Loading.text, percent / 100f)
        AuroraButton(AuroraStrings.Next.text, { percent = (percent + 25) % 125 })
    }
}

@Composable
internal fun ProgressVariantExample() {
    Column(Modifier.widthIn(max = 340.dp), verticalArrangement = Arrangement.spacedBy(12.dp),
        horizontalAlignment = Alignment.CenterHorizontally) {
        var waiting by remember { mutableStateOf(true) }.forCode("waiting")
        AuroraProgress(AuroraStrings.Loading.text, if (waiting) null else .6f)
        AuroraSwitch(AuroraStrings.MeterUnknown.text, waiting, { waiting = it })
    }
}
