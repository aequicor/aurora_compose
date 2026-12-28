package ru.aequicor.uikit.gallery.demos

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import ru.aequicor.uikit.components.AuroraButton
import ru.aequicor.uikit.components.AuroraButtonStyle
import ru.aequicor.uikit.components.AuroraIconButton
import ru.aequicor.uikit.icons.AuroraIcons
import ru.aequicor.uikit.theme.Aurora
import ru.aequicor.uikit.tokens.AuroraStrings

@Composable
fun ButtonDemo(modifier: Modifier = Modifier) {
    Column(
        modifier = modifier,
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(Aurora.spacing.large),
    ) {
        Row(horizontalArrangement = Arrangement.spacedBy(Aurora.spacing.medium)) {
            AuroraButton(text = AuroraStrings.Primary.text, onClick = {})
            AuroraButton(text = AuroraStrings.Secondary.text, onClick = {}, style = AuroraButtonStyle.Secondary)
        }
        Row(horizontalArrangement = Arrangement.spacedBy(Aurora.spacing.medium)) {
            AuroraButton(text = AuroraStrings.Ghost.text, onClick = {}, style = AuroraButtonStyle.Ghost)
            AuroraButton(
                text = AuroraStrings.PlayDemo.text,
                onClick = {},
                leadingIcon = AuroraIcons.Play,
            )
        }
        AuroraIconButton(
            icon = AuroraIcons.Sun,
            contentDescription = null,
            onClick = {},
        )
    }
}
