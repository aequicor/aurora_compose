package ru.aequicor.uikit.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.unit.dp
import ru.aequicor.uikit.theme.Aurora
import ru.aequicor.uikit.tokens.toMillisInt

@Composable
fun AuroraTabs(
    tabs: List<String>,
    selectedTabIndex: Int,
    onTabSelected: (Int) -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = Aurora.colors
    val shapes = Aurora.shapes
    val motion = Aurora.motion
    Row(
        modifier = modifier
            .background(colors.surfaceInset, shapes.pill)
            .padding(4.dp),
        horizontalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        tabs.forEachIndexed { index, title ->
            val isSelected = index == selectedTabIndex
            val containerColor by animateColorAsState(
                targetValue = if (isSelected) colors.surfaceContainer else colors.background.copy(alpha = 0f),
                animationSpec = tween(motion.fast.toMillisInt()),
                label = "tabContainer",
            )
            Text(
                text = title,
                style = Aurora.typography.label,
                color = if (isSelected) colors.textPrimary else colors.textSecondary,
                modifier = Modifier
                    .clip(shapes.pill)
                    .background(containerColor)
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null,
                    ) {
                        onTabSelected(index)
                    }
                    .padding(horizontal = 12.dp, vertical = 4.dp),
            )
        }
    }
}
