package ru.aequicor.uikit.pages.status_dot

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
internal fun StatusDotBasicExample() {
    Column(Modifier.widthIn(max = 340.dp), verticalArrangement = Arrangement.spacedBy(12.dp),
        horizontalAlignment = Alignment.CenterHorizontally) {
        var done by remember { mutableStateOf(true) }.forCode("done")
        AuroraStatusDot(if (done) AuroraStrings.Done.text else AuroraStrings.Loading.text,
            if (done) AuroraStatusTone.Success else AuroraStatusTone.Info)
        AuroraSwitch(AuroraStrings.Done.text, done, { done = it })
    }
}

@Composable
internal fun StatusDotVariantExample() {
    Column(Modifier.widthIn(max = 340.dp), verticalArrangement = Arrangement.spacedBy(12.dp),
        horizontalAlignment = Alignment.CenterHorizontally) {
        var text by remember { mutableStateOf(false) }.forCode("text")
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
            AuroraStatusDot(AuroraStrings.Error.text, AuroraStatusTone.Error, showLabel = text)
            if (!text) AuroraText(AuroraStrings.TransferNetwork.text)
        }
        AuroraSwitch(AuroraStrings.Caption.text, text, { text = it })
    }
}
