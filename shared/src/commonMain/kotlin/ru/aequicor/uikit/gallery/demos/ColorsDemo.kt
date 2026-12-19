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

@Composable
fun ColorsDemo(modifier: Modifier = Modifier) {
    val colors = Aurora.colors
    val swatches = listOf(
        "Background" to colors.background,
        "Surface" to colors.surface,
        "Container" to colors.surfaceContainer,
        "Inset" to colors.surfaceInset,
        "Border" to colors.borderStrong,
        "Primary" to colors.primary,
        "Primary container" to colors.primaryContainer,
        "Success" to colors.success,
        "Warning" to colors.warning,
        "Danger" to colors.danger,
        "Info" to colors.info,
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
