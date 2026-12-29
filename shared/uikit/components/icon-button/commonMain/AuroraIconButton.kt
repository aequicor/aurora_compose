package ru.aequicor.uikit.components

import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.dp
import ru.aequicor.uikit.effects.hoverEffect
import ru.aequicor.uikit.motion.Press
import ru.aequicor.uikit.primitives.keyboardFocusRing
import ru.aequicor.uikit.theme.Aurora

@Composable
fun AuroraIconButton(
    icon: ImageVector,
    contentDescription: String?,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    selected: Boolean = false,
    shape: Shape? = null,
) {
    AuroraCompactButton(onClick, modifier, selected, shape) { tint ->
        Icon(
            imageVector = icon,
            contentDescription = contentDescription,
            tint = tint,
            modifier = Modifier.size(16.dp),
        )
    }
}

@Composable
internal fun AuroraCompactButton(
    onClick: () -> Unit,
    modifier: Modifier,
    selected: Boolean,
    shape: Shape?,
    content: @Composable (Color) -> Unit,
) {
    val colors = Aurora.colors
    val shapes = Aurora.shapes
    val buttonShape = shape ?: shapes.small
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val scale = Press.Compact.scale(isPressed)
    val tint = if (selected) colors.onPrimaryContainer else colors.textSecondary
    Box(
        modifier = modifier
            .size(32.dp)
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            }
            .hoverEffect(
                shape = buttonShape,
                interactionSource = interactionSource,
                backgroundColor = if (selected) colors.primaryContainer else colors.background.copy(alpha = 0f),
                hoverColor = if (selected) colors.primaryContainer else colors.surfaceInset,
            )
            .keyboardFocusRing(buttonShape)
            .clickable(
                interactionSource = interactionSource,
                indication = null,
                onClick = onClick,
            ),
        contentAlignment = Alignment.Center,
    ) {
        content(tint)
    }
}
