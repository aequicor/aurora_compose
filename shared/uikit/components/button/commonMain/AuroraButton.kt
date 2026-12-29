package ru.aequicor.uikit.components

import androidx.compose.foundation.border
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.compositeOver
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import ru.aequicor.uikit.motion.smoothContentSize
import ru.aequicor.uikit.effects.hoverEffect
import ru.aequicor.uikit.motion.Press
import ru.aequicor.uikit.primitives.GalleryText as Text
import ru.aequicor.uikit.primitives.LocalCanvasText
import ru.aequicor.uikit.primitives.auroraClickable
import ru.aequicor.uikit.theme.Aurora

enum class AuroraButtonStyle {
    Primary,
    Secondary,
    Ghost,
}

@Composable
fun AuroraButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    style: AuroraButtonStyle = AuroraButtonStyle.Primary,
    leadingIcon: ImageVector? = null,
    interactionSource: MutableInteractionSource = remember { MutableInteractionSource() },
) {
    val colors = Aurora.colors
    val shapes = Aurora.shapes
    val isPressed by interactionSource.collectIsPressedAsState()
    val scale = Press.Standard.scale(isPressed)
    val containerColor = when (style) {
        AuroraButtonStyle.Primary -> colors.primary
        AuroraButtonStyle.Secondary -> colors.surfaceContainer
        AuroraButtonStyle.Ghost -> Color.Transparent
    }
    val hoverColor = if (style == AuroraButtonStyle.Primary)
        colors.onPrimary.copy(alpha = .08f).compositeOver(colors.primary)
    else colors.surfaceInset
    val contentColor = when (style) {
        AuroraButtonStyle.Primary -> colors.onPrimary
        AuroraButtonStyle.Secondary,
        AuroraButtonStyle.Ghost,
        -> colors.textPrimary
    }
    Row(
        modifier = modifier
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            }
            .hoverEffect(shapes.pill, interactionSource, containerColor, hoverColor)
            .then(
                if (style == AuroraButtonStyle.Secondary) {
                    Modifier.border(1.dp, colors.border, shapes.pill)
                } else {
                    Modifier
                },
            )
            .auroraClickable(
                shape = shapes.pill,
                role = Role.Button,
                interactionSource = interactionSource,
                onPrimary = style == AuroraButtonStyle.Primary,
                onClick = onClick,
            )
            .height(36.dp)
            .padding(horizontal = 16.dp)
            .smoothContentSize(),
        horizontalArrangement = Arrangement.Center,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        leadingIcon?.let {
            Icon(
                imageVector = it,
                contentDescription = null,
                tint = contentColor,
                modifier = Modifier.size(14.dp),
            )
            Spacer(Modifier.width(6.dp))
        }
        CompositionLocalProvider(LocalCanvasText provides (scale != 1f || LocalCanvasText.current)) {
            Text(
                text = text,
                style = Aurora.typography.buttonLabel,
                color = contentColor,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}
