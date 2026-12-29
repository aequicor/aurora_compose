package ru.aequicor.uikit.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import ru.aequicor.uikit.effects.hoverAction
import ru.aequicor.uikit.primitives.GalleryText as Text
import ru.aequicor.uikit.theme.Aurora

@Composable
fun AuroraTabs(
    tabs: List<String>,
    selectedTabIndex: Int,
    onTabSelected: (Int) -> Unit,
    modifier: Modifier = Modifier,
    labelWidths: List<Dp> = emptyList(),
    compact: Boolean = false,
) {
    val colors = Aurora.colors
    val shapes = Aurora.shapes
    Row(
        modifier = modifier
            .background(colors.surfaceInset, shapes.pill)
            .padding(4.dp),
        horizontalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        tabs.forEachIndexed { index, title ->
            val isSelected = index == selectedTabIndex
            val containerColor = if (isSelected) colors.surfaceContainer else colors.surfaceInset
            Text(
                text = title,
                textAlign = TextAlign.Center,
                style = Aurora.typography.label,
                color = if (isSelected) colors.textPrimary else colors.textSecondary,
                modifier = Modifier
                    .semantics { selected = isSelected }
                    .hoverAction(
                        shape = shapes.pill,
                        backgroundColor = containerColor,
                        hoverColor = if (isSelected) colors.surfaceContainer else colors.navigationSelectedHover,
                    ) { onTabSelected(index) }
                    .padding(horizontal = if (compact) 6.dp else 12.dp, vertical = 4.dp)
                    .then(labelWidths.getOrNull(index)?.let { Modifier.width(it) } ?: Modifier),
            )
        }
    }
}
