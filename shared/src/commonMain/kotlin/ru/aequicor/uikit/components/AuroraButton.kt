package ru.aequicor.uikit.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsHoveredAsState
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import ru.aequicor.uikit.icons.AuroraIcons
import ru.aequicor.uikit.theme.Aurora
import ru.aequicor.uikit.theme.AuroraTheme
import ru.aequicor.uikit.theme.ThemeMode
import ru.aequicor.uikit.tokens.toMillisInt
import ru.aequicor.uikit.tokens.AuroraStrings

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
) {
    val colors = Aurora.colors
    val shapes = Aurora.shapes
    val motion = Aurora.motion
    val interactionSource = remember { MutableInteractionSource() }
    val isHovered by interactionSource.collectIsHoveredAsState()
    val isPressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (isPressed) 0.97f else 1f,
        animationSpec = motion.gentleSpring,
        label = "buttonScale",
    )
    val containerColor by animateColorAsState(
        targetValue = when (style) {
            AuroraButtonStyle.Primary -> colors.primary
            AuroraButtonStyle.Secondary ->
                if (isHovered) colors.surfaceInset else colors.surfaceContainer
            AuroraButtonStyle.Ghost ->
                if (isHovered) colors.surfaceInset else colors.background.copy(alpha = 0f)
        },
        animationSpec = tween(motion.fast.toMillisInt()),
        label = "buttonContainer",
    )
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
            .clip(shapes.pill)
            .background(containerColor)
            .then(
                if (style == AuroraButtonStyle.Secondary) {
                    Modifier.border(1.dp, colors.border, shapes.pill)
                } else {
                    Modifier
                },
            )
            .clickable(
                interactionSource = interactionSource,
                indication = null,
                onClick = onClick,
            )
            .height(36.dp)
            .padding(horizontal = 16.dp),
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
        Text(
            text = text,
            style = Aurora.typography.label,
            color = contentColor,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

@Preview
@Composable
private fun AuroraButtonPreview() {
    AuroraTheme(themeMode = ThemeMode.AuroraLight) {
        Column(
            modifier = Modifier
                .background(Aurora.colors.background)
                .padding(24.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            AuroraButton(text = AuroraStrings.Primary.text, onClick = {})
            AuroraButton(text = AuroraStrings.Secondary.text, onClick = {}, style = AuroraButtonStyle.Secondary)
            AuroraButton(text = AuroraStrings.Ghost.text, onClick = {}, style = AuroraButtonStyle.Ghost)
            AuroraButton(
                text = AuroraStrings.Replay.text,
                onClick = {},
                style = AuroraButtonStyle.Secondary,
                leadingIcon = AuroraIcons.Replay,
            )
        }
    }
}
