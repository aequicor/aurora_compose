package ru.aequicor.uikit.pages.icon_button

import androidx.compose.runtime.*
import ru.aequicor.uikit.components.*
import ru.aequicor.uikit.gallery.forCode
import ru.aequicor.uikit.icons.AuroraIcons
import ru.aequicor.uikit.tokens.AuroraStrings

@Composable
internal fun IconToggleExample() {
    var favorite by remember { mutableStateOf(false) }.forCode("favorite")
    AuroraIconButton(
        icon = AuroraIcons.Star,
        selected = favorite,
        contentDescription = if (favorite) AuroraStrings.IconUnfavorite.text else AuroraStrings.Favorite.text,
        onClick = { favorite = !favorite },
    )
}

@Composable
internal fun IconNameExample() {
    var favorite by remember { mutableStateOf(false) }.forCode("favorite")
    val label = if (favorite) AuroraStrings.IconUnfavorite.text else AuroraStrings.Favorite.text
    AuroraTooltip(text = label) {
        AuroraIconButton(
            icon = AuroraIcons.Star,
            contentDescription = label,
            selected = favorite,
            onClick = { favorite = !favorite },
        )
    }
}
