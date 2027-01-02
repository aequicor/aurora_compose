package ru.aequicor.uikit.pages.alert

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
internal fun AlertBasicExample() {
    Column(Modifier.widthIn(max = 340.dp), verticalArrangement = Arrangement.spacedBy(12.dp),
        horizontalAlignment = Alignment.CenterHorizontally) {
        var visible by remember { mutableStateOf(true) }.forCode("visible")
        AuroraAlert(AuroraStrings.NoticeSample.text, AuroraStrings.NoticeDetail.text,
            tone = AuroraStatusTone.Success, visible = visible, onDismiss = { visible = false })
        if (!visible) AuroraButton(AuroraStrings.NoticeShow.text, { visible = true })
    }
}

@Composable
internal fun AlertVariantExample() {
    Column(Modifier.widthIn(max = 340.dp), verticalArrangement = Arrangement.spacedBy(12.dp),
        horizontalAlignment = Alignment.CenterHorizontally) {
        var failed by remember { mutableStateOf(true) }.forCode("failed")
        AuroraAlert(if (failed) AuroraStrings.Error.text else AuroraStrings.Success.text, "",
            tone = if (failed) AuroraStatusTone.Error else AuroraStatusTone.Success)
        AuroraSwitch(AuroraStrings.Error.text, failed, { failed = it })
    }
}
