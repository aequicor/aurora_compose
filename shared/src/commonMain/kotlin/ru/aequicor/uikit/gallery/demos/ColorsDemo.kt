package ru.aequicor.uikit.gallery.demos

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import ru.aequicor.uikit.theme.Aurora
import ru.aequicor.uikit.tokens.AuroraStrings

@Composable
fun ColorsDemo(modifier: Modifier = Modifier) {
    val colors = Aurora.colors
    val swatches = listOf(
        AuroraStrings.Background.text to colors.background,
        AuroraStrings.Surface.text to colors.surface,
        AuroraStrings.Container.text to colors.surfaceContainer,
        AuroraStrings.Inset.text to colors.surfaceInset,
        AuroraStrings.Border.text to colors.borderStrong,
        AuroraStrings.PrimaryColor.text to colors.primary,
        AuroraStrings.PrimaryContainer.text to colors.primaryContainer,
        AuroraStrings.Success.text to colors.success,
        AuroraStrings.Warning.text to colors.warning,
        AuroraStrings.Danger.text to colors.danger,
        AuroraStrings.Info.text to colors.info,
    )
    BoxWithConstraints(modifier = modifier) {
        val showLabels = maxWidth > 320.dp
        Column(verticalArrangement = Arrangement.spacedBy(Aurora.spacing.small)) {
            swatches.chunked(4).forEach { rowSwatches ->
                Row(horizontalArrangement = Arrangement.spacedBy(Aurora.spacing.small)) {
                    rowSwatches.forEach { (name, color) ->
                        Column(
                            modifier = Modifier.weight(1f),
                            horizontalAlignment = Alignment.CenterHorizontally,
                        ) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(30.dp)
                                    .background(color, Aurora.shapes.small)
                                    .border(1.dp, colors.border, Aurora.shapes.small),
                            )
                            if (showLabels) {
                                Spacer(Modifier.height(3.dp))
                                Text(
                                    text = name,
                                    style = Aurora.typography.caption,
                                    color = colors.textTertiary,
                                    maxLines = 1,
                                )
                            }
                        }
                    }
                    repeat(4 - rowSwatches.size) {
                        Spacer(Modifier.weight(1f))
                    }
                }
            }
        }
    }
}
