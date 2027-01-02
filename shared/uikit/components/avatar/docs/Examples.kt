package ru.aequicor.uikit.pages.avatar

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
internal fun AvatarBasicExample() {
    Column(Modifier.widthIn(max = 340.dp), verticalArrangement = Arrangement.spacedBy(12.dp),
        horizontalAlignment = Alignment.CenterHorizontally) {
        var large by remember { mutableStateOf(false) }.forCode("large")
        Box(Modifier.size(56.dp), contentAlignment = Alignment.Center) {
            AuroraAvatar(AuroraStrings.PortraitSample.text, size = if (large) 56.dp else 40.dp)
        }
        AuroraSwitch(AuroraStrings.PortraitLarge.text, large, { large = it })
    }
}

@Composable
internal fun AvatarVariantExample() {
    Column(Modifier.widthIn(max = 340.dp), verticalArrangement = Arrangement.spacedBy(12.dp),
        horizontalAlignment = Alignment.CenterHorizontally) {
        var named by remember { mutableStateOf(false) }.forCode("named")
        AuroraAvatar(if (named) AuroraStrings.PortraitSample.text else "")
        AuroraSwitch(AuroraStrings.Name.text, named, { named = it })
    }
}
