package ru.aequicor.uikit.pages.hover_effect

import ru.aequicor.uikit.gallery.motion.rememberExampleValue
import ru.aequicor.uikit.gallery.widestLabel
import androidx.compose.foundation.border
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import ru.aequicor.uikit.effects.hoverEffect
import ru.aequicor.uikit.icons.AuroraIcons
import ru.aequicor.uikit.primitives.auroraSelectable
import ru.aequicor.uikit.theme.Aurora
import ru.aequicor.uikit.tokens.AuroraStrings

@Composable
internal fun HoverDemo(compact: Boolean = false) {
    var selected by rememberExampleValue("selected", -1)
    val colors = Aurora.colors
    val samples = listOf(
        Triple(AuroraStrings.Circle, CircleShape, AuroraIcons.Star),
        Triple(AuroraStrings.Tile, Aurora.shapes.medium, AuroraIcons.GridView),
        Triple(AuroraStrings.Pill, Aurora.shapes.pill, AuroraIcons.Sparkles),
    )
    val size = if (compact) 48.dp else 64.dp
    FlowRow(
        modifier = Modifier.selectableGroup(),
        horizontalArrangement = Arrangement.spacedBy(if (compact) 12.dp else 24.dp, Alignment.CenterHorizontally),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        samples.forEachIndexed { i, (label, shape, icon) ->
            val interactions = remember { MutableInteractionSource() }
            val active = i == selected
            Column(
                modifier = Modifier.widthIn(min = label.widestLabel()),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Box(
                    modifier = Modifier.size(if (i == 2) size * 1.75f else size, size)
                        .hoverEffect(shape, interactions, colors.surfaceContainer, colors.primaryContainer)
                        .border(1.dp, colors.border, shape)
                        .auroraSelectable(active, shape, interactions, onClick = { selected = i }),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(if (active) AuroraIcons.Check else icon, label.text, tint = colors.primary, modifier = Modifier.size(24.dp))
                }
                Text(label.text, color = colors.textSecondary, style = Aurora.typography.label)
            }
        }
    }
}
