package ru.aequicor.uikit.pages.hover_effect

import androidx.compose.foundation.border
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import ru.aequicor.uikit.effects.hoverEffect
import ru.aequicor.uikit.gallery.Label
import ru.aequicor.uikit.icons.AuroraIcons
import ru.aequicor.uikit.primitives.keyboardFocusRing
import ru.aequicor.uikit.theme.Aurora

@Composable
internal fun HoverDemo() {
    var selected by remember { mutableIntStateOf(-1) }
    val colors = Aurora.colors
    val samples = listOf(
        Triple(Label("Круг", "Circle"), CircleShape, AuroraIcons.Star),
        Triple(Label("Плитка", "Tile"), Aurora.shapes.medium, AuroraIcons.GridView),
        Triple(Label("Капсула", "Pill"), Aurora.shapes.pill, AuroraIcons.Sparkles),
    )
    FlowRow(
        modifier = Modifier.selectableGroup(),
        horizontalArrangement = Arrangement.spacedBy(24.dp, Alignment.CenterHorizontally),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        samples.forEachIndexed { i, (label, shape, icon) ->
            val interactions = remember { MutableInteractionSource() }
            val active = i == selected
            Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Box(
                    modifier = Modifier.size(if (i == 2) 112.dp else 64.dp, 64.dp)
                        .hoverEffect(shape, interactions, colors.surfaceContainer, colors.primaryContainer)
                        .border(1.dp, colors.border, shape)
                        .keyboardFocusRing(shape)
                        .selectable(active, interactions, indication = null, role = Role.RadioButton, onClick = { selected = i }),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(if (active) AuroraIcons.Check else icon, label.text, tint = colors.primary, modifier = Modifier.size(24.dp))
                }
                Text(label.text, color = colors.textSecondary, style = Aurora.typography.label)
            }
        }
    }
}
