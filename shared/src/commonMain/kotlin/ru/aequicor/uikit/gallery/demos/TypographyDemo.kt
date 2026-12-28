package ru.aequicor.uikit.gallery.demos

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import ru.aequicor.uikit.theme.Aurora
import ru.aequicor.uikit.tokens.AuroraStrings

@Composable
fun TypographyDemo(modifier: Modifier = Modifier) {
    val typography = Aurora.typography
    val colors = Aurora.colors
    Column(
        modifier = modifier,
        verticalArrangement = Arrangement.spacedBy(Aurora.spacing.extraSmall),
    ) {
        Text(text = AuroraStrings.Display.text, style = typography.display, color = colors.textPrimary)
        Text(text = AuroraStrings.TitleLarge.text, style = typography.titleLarge, color = colors.textPrimary)
        Text(text = AuroraStrings.TitleMedium.text, style = typography.titleMedium, color = colors.textPrimary)
        Text(
            text = AuroraStrings.BodySample.text,
            style = typography.body,
            color = colors.textSecondary,
        )
        Text(
            text = AuroraStrings.CaptionSample.text,
            style = typography.caption,
            color = colors.textTertiary,
        )
    }
}
