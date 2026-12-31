package ru.aequicor.uikit.components

import ru.aequicor.uikit.tokens.AuroraInternalApi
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
import androidx.compose.ui.input.pointer.PointerIcon
import androidx.compose.ui.input.pointer.pointerHoverIcon
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import ru.aequicor.uikit.primitives.keyboardFocusRing
import ru.aequicor.uikit.effects.hoverEffect
import ru.aequicor.uikit.motion.Press
import ru.aequicor.uikit.primitives.auroraClickable
import ru.aequicor.uikit.theme.Aurora

@AuroraInternalApi
val CompactButtonSize = 32.dp

@Composable
fun AuroraIconButton(
    icon: ImageVector,
    contentDescription: String?,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    selected: Boolean = false,
    shape: Shape? = null,
    interactionSource: MutableInteractionSource = remember { MutableInteractionSource() },
) {
    AuroraCompactButton(onClick, modifier, selected, shape, interactionSource) { tint ->
        Icon(
            imageVector = icon,
            contentDescription = contentDescription,
            tint = tint,
            modifier = Modifier.size(16.dp),
        )
    }
}

/** An application-provided glyph gets the same shape, interaction and keyboard handling. */
@Composable
fun AuroraIconButton(
    contentDescription: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    targetSize: Dp = 32.dp,
    content: @Composable () -> Unit,
) {
    val shape = Aurora.shapes.small
    val area = modifier.size(targetSize).keyboardFocusRing(shape)
        .semantics { this.contentDescription = contentDescription }
    AuroraCompactButton(onClick, area, selected = false, shape = shape, enabled = enabled) { content() }
}

@Composable
@AuroraInternalApi
fun AuroraCompactButton(
    onClick: () -> Unit,
    modifier: Modifier,
    selected: Boolean,
    shape: Shape?,
    interactionSource: MutableInteractionSource = remember { MutableInteractionSource() },
    enabled: Boolean = true,
    content: @Composable (Color) -> Unit,
) {
    val colors = Aurora.colors
    val shapes = Aurora.shapes
    val buttonShape = shape ?: shapes.small
    val isPressed by interactionSource.collectIsPressedAsState()
    val scale = Press.Compact.scale(isPressed)
    val tint = if (selected) colors.onPrimaryContainer else colors.textSecondary
    Box(
        modifier = modifier
            .size(CompactButtonSize)
            .then(if (enabled) Modifier.pointerHoverIcon(PointerIcon.Hand) else Modifier)
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            }
            .hoverEffect(
                shape = buttonShape,
                interactionSource = interactionSource,
                backgroundColor = if (selected) colors.primaryContainer else colors.background.copy(alpha = 0f),
                hoverColor = if (selected) colors.primaryContainer else if (enabled) colors.surfaceInset else Color.Transparent,
            )
            .auroraClickable(
                shape = buttonShape,
                interactionSource = interactionSource,
                onClick = onClick,
                enabled = enabled,
            ),
        contentAlignment = Alignment.Center,
    ) {
        content(tint)
    }
}
