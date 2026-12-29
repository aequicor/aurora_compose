package ru.aequicor.uikit.gallery.demos

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import ru.aequicor.uikit.gallery.dpValue
import ru.aequicor.uikit.gallery.tokenTarget
import ru.aequicor.uikit.primitives.GalleryText as Text
import ru.aequicor.uikit.theme.Aurora

@Composable
fun SpacingDemo(modifier: Modifier = Modifier, compact: Boolean = false) {
    val spacing = Aurora.spacing
    val colors = Aurora.colors
    val steps = listOf(
        spacing.tiny,
        spacing.extraSmall,
        spacing.small,
        spacing.medium,
        spacing.large,
        spacing.extraLarge,
        spacing.extraExtraLarge,
    )
    Column(
        modifier = modifier,
        verticalArrangement = Arrangement.spacedBy(if (compact) spacing.extraSmall else spacing.small),
    ) {
        val names = listOf("tiny", "extraSmall", "small", "medium", "large", "extraLarge", "extraExtraLarge")
        steps.forEachIndexed { index, step ->
            Row(Modifier.tokenTarget("spacing.${names[index]}").padding(horizontal = spacing.extraSmall, vertical = if (compact) 0.dp else spacing.extraSmall), verticalAlignment = Alignment.CenterVertically) {
                Text(names[index], style = Aurora.typography.label, modifier = Modifier.width(126.dp))
                Text(
                    text = step.dpValue(),
                    style = Aurora.typography.caption,
                    color = colors.textTertiary,
                    modifier = Modifier.width(48.dp),
                )
                Box(
                    modifier = Modifier
                        .width(step)
                        .height(10.dp)
                        .background(
                            color = if (index % 2 == 0) colors.primary else colors.primary.copy(alpha = 0.55f),
                            shape = Aurora.shapes.pill,
                        ),
                )
            }
        }
    }
}
