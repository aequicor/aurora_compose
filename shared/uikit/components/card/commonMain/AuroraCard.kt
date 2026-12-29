package ru.aequicor.uikit.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsHoveredAsState
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import ru.aequicor.uikit.motion.surfacePress
import ru.aequicor.uikit.motion.smoothContentSize
import ru.aequicor.uikit.motion.surfaceTint
import ru.aequicor.uikit.primitives.keyboardFocusRing
import ru.aequicor.uikit.theme.Aurora

@Composable
fun AuroraCard(
    modifier: Modifier = Modifier,
    onClick: (() -> Unit)? = null,
    contentPadding: PaddingValues = PaddingValues(12.dp),
    content: @Composable ColumnScope.() -> Unit,
) {
    val colors = Aurora.colors
    val shapes = Aurora.shapes
    val interactionSource = remember { MutableInteractionSource() }
    val isHovered by interactionSource.collectIsHoveredAsState()
    val borderColor = surfaceTint(
        if (isHovered && onClick != null) colors.borderStrong else colors.border,
    )
    Column(
        modifier = modifier
            .then(
                if (onClick == null) Modifier else Modifier
                    .keyboardFocusRing(shapes.large)
                    .clickable(interactionSource = interactionSource, indication = null, onClick = onClick)
                    .surfacePress(interactionSource),
            )
            .background(colors.surfaceContainer, shapes.large)
            .border(1.dp, borderColor, shapes.large)
            .padding(contentPadding)
            .smoothContentSize(),
        content = content,
    )
}
