package ru.aequicor.uikit.gallery.demos

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import ru.aequicor.uikit.gallery.cornerValue
import ru.aequicor.uikit.gallery.tokenTarget
import ru.aequicor.uikit.primitives.GalleryText as Text
import ru.aequicor.uikit.theme.Aurora

@Composable
fun ShapesDemo(modifier: Modifier = Modifier) {
    val shapes = Aurora.shapes
    val colors = Aurora.colors
    val entries = listOf(
        "extraSmall" to shapes.extraSmall,
        "small" to shapes.small,
        "medium" to shapes.medium,
        "large" to shapes.large,
        "extraLarge" to shapes.extraLarge,
        "pill" to shapes.pill,
    )
    FlowRow(
        modifier = modifier,
        horizontalArrangement = Arrangement.spacedBy(Aurora.spacing.small),
    ) {
        entries.forEach { (name, shape) ->
            Column(Modifier.tokenTarget("shapes.$name").padding(6.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                Box(
                    modifier = Modifier
                        .size(32.dp)
                        .background(colors.primaryContainer, shape),
                )
                Spacer(Modifier.height(4.dp))
                Text(name, style = Aurora.typography.caption, color = colors.textPrimary)
                Text(
                    text = shape.cornerValue(),
                    style = Aurora.typography.caption,
                    color = colors.textTertiary,
                )
            }
        }
    }
}
