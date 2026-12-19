package ru.aequicor.uikit.gallery.demos

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import ru.aequicor.uikit.theme.Aurora

@Composable
fun TypographyDemo(modifier: Modifier = Modifier) {
    val typography = Aurora.typography
    val colors = Aurora.colors
    Column(
        modifier = modifier,
        verticalArrangement = Arrangement.spacedBy(Aurora.spacing.extraSmall),
    ) {
        Text(text = "Display", style = typography.display, color = colors.textPrimary)
        Text(text = "Title large", style = typography.titleLarge, color = colors.textPrimary)
        Text(text = "Title medium", style = typography.titleMedium, color = colors.textPrimary)
        Text(
            text = "Body — labels, descriptions and default text",
            style = typography.body,
            color = colors.textSecondary,
        )
        Text(
            text = "Caption and metadata",
            style = typography.caption,
            color = colors.textTertiary,
        )
    }
}
