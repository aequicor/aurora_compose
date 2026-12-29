package ru.aequicor.uikit.effects

import androidx.compose.foundation.background
import androidx.compose.foundation.interaction.InteractionSource
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsHoveredAsState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.compositeOver
import ru.aequicor.uikit.motion.surfaceTint
import ru.aequicor.uikit.motion.LocalMotionFrame
import androidx.compose.ui.graphics.lerp
import ru.aequicor.uikit.primitives.auroraClickable
import ru.aequicor.uikit.theme.Aurora

/**
 * Place before clickable/selectable and share its interaction source. The outer clip
 * also bounds press and focus indications drawn by downstream modifiers.
 */
@Composable
fun Modifier.hoverEffect(
    shape: Shape,
    interactionSource: InteractionSource,
    backgroundColor: Color = Color.Transparent,
    hoverColor: Color = Aurora.colors.surfaceInset,
): Modifier {
    val frame = LocalMotionFrame.current
    if (frame?.scenario == "hover") {
        val start = if (backgroundColor.alpha == 0f) hoverColor.copy(alpha = 0f) else backgroundColor
        return clip(shape).background(lerp(start, hoverColor, frame.progress))
    }
    val hovered by interactionSource.collectIsHoveredAsState()
    // Color.Transparent is transparent *black*. Keep the visible endpoint's RGB
    // while fading so intermediate frames don't flash grey over a light surface.
    val target = if (hovered) hoverColor else backgroundColor
    val other = if (hovered) backgroundColor else hoverColor
    val tint = surfaceTint(if (target.alpha == 0f) other.copy(alpha = 0f) else target)
    return clip(shape).background(tint)
}

/**
 * Clickable surfaces get exactly one hover layer. The default Compose indication
 * would draw a second, instant grey overlay on top of the animated tint.
 */
@Composable
fun Modifier.hoverAction(
    shape: Shape,
    backgroundColor: Color = Color.Transparent,
    hoverColor: Color = if (backgroundColor.alpha == 0f) {
        Aurora.colors.navigationHover
    } else {
        Aurora.colors.primary.copy(alpha = .065f).compositeOver(backgroundColor)
    },
    onClick: () -> Unit,
): Modifier {
    val source = remember { MutableInteractionSource() }
    return hoverEffect(shape, source, backgroundColor, hoverColor)
        .auroraClickable(shape, source, onClick = onClick)
}
