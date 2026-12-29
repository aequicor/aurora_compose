package ru.aequicor.uikit.gallery.demos

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import ru.aequicor.uikit.components.AuroraButton
import ru.aequicor.uikit.components.AuroraButtonStyle
import ru.aequicor.uikit.icons.AuroraIcons
import ru.aequicor.uikit.theme.Aurora
import ru.aequicor.uikit.theme.AuroraTheme
import ru.aequicor.uikit.theme.ThemeMode
import ru.aequicor.uikit.tokens.AuroraStrings

@Composable
fun ButtonDemo(modifier: Modifier = Modifier) {
    Column(
        modifier = modifier,
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(Aurora.spacing.large),
    ) {
        FlowRow(horizontalArrangement = Arrangement.spacedBy(Aurora.spacing.medium, Alignment.CenterHorizontally), verticalArrangement = Arrangement.spacedBy(Aurora.spacing.small)) {
            AuroraButton(text = AuroraStrings.Primary.text, onClick = {})
            AuroraButton(text = AuroraStrings.Secondary.text, onClick = {}, style = AuroraButtonStyle.Secondary)
        }
        FlowRow(horizontalArrangement = Arrangement.spacedBy(Aurora.spacing.medium, Alignment.CenterHorizontally), verticalArrangement = Arrangement.spacedBy(Aurora.spacing.small)) {
            AuroraButton(text = AuroraStrings.Ghost.text, onClick = {}, style = AuroraButtonStyle.Ghost)
            AuroraButton(
                text = AuroraStrings.PlayDemo.text,
                onClick = {},
                leadingIcon = AuroraIcons.Play,
            )
        }
    }
}

@Preview
@Composable
private fun AuroraButtonPreview() {
    AuroraTheme(ThemeMode.AuroraLight) { ButtonDemo() }
}
