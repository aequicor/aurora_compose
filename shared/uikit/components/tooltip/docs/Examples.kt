package ru.aequicor.uikit.pages.tooltip

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import ru.aequicor.uikit.components.*
import ru.aequicor.uikit.gallery.forCode
import ru.aequicor.uikit.icons.AuroraIcons
import ru.aequicor.uikit.theme.Aurora
import ru.aequicor.uikit.tokens.AuroraStrings

@Composable
internal fun HintAnchorExample() {
    var saved by remember { mutableStateOf(false) }.forCode("saved")
    val action = if (saved) AuroraStrings.IconUnfavorite.text else AuroraStrings.Favorite.text
    AuroraTooltip(text = action) {
        AuroraIconButton(
            icon = AuroraIcons.Star,
            contentDescription = action,
            selected = saved,
            onClick = { saved = !saved },
        )
    }
}

@Composable
internal fun HintDisplayExample() {
    var visible by remember { mutableStateOf(false) }.forCode("visible")
    AuroraTooltip(
        text = AuroraStrings.PrimaryColor.text,
        visible = visible,
        leading = { Box(Modifier.size(16.dp).background(Aurora.colors.primary, Aurora.shapes.pill)) },
    ) {
        AuroraButton(
            text = if (visible) AuroraStrings.HideHint.text else AuroraStrings.ShowHint.text,
            onClick = { visible = !visible },
        )
    }
}
