package ru.aequicor.uikit.gallery.demos

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import ru.aequicor.uikit.theme.Aurora

@Composable
fun ShapesDemo(modifier: Modifier = Modifier) {
    val shapes = Aurora.shapes
    val colors = Aurora.colors
    val entries = listOf(
        "6" to shapes.extraSmall,
        "10" to shapes.small,
        "14" to shapes.medium,
        "20" to shapes.large,
        "28" to shapes.extraLarge,
    )
    Row(
        modifier = modifier,
        horizontalArrangement = Arrangement.spacedBy(Aurora.spacing.small),
    ) {
        entries.forEach { (label, shape) ->
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Box(
                    modifier = Modifier
                        .size(32.dp)
                        .background(colors.primaryContainer, shape),
                )
                Spacer(Modifier.height(4.dp))
                Text(
                    text = label,
                    style = Aurora.typography.caption,
                    color = colors.textTertiary,
                )
            }
        }
    }
}
