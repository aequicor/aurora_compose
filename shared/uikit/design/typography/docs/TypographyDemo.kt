package ru.aequicor.uikit.gallery.demos

import androidx.compose.foundation.layout.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import ru.aequicor.uikit.gallery.typeValue
import ru.aequicor.uikit.gallery.tokenTarget
import ru.aequicor.uikit.primitives.GalleryText as Text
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
        Spacer(Modifier.height(12.dp))
        for ((role, style) in listOf(
            "display" to typography.display, "titleLarge" to typography.titleLarge, "titleMedium" to typography.titleMedium,
            "titleSmall" to typography.titleSmall, "bodyLarge" to typography.bodyLarge, "body" to typography.body,
            "bodySmall" to typography.bodySmall, "detail" to typography.detail, "label" to typography.label,
            "buttonLabel" to typography.buttonLabel, "caption" to typography.caption, "code" to typography.code,
        )) {
            Row(Modifier.fillMaxWidth().tokenTarget("typography.$role").padding(4.dp), verticalAlignment = Alignment.CenterVertically) {
                Text(role, Modifier.weight(1f), style = style)
                Text(style.typeValue(), style = typography.code,
                    color = colors.textSecondary)
            }
        }
    }
}
