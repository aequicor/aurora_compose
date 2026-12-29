package ru.aequicor.uikit.motion

import androidx.compose.animation.*
import androidx.compose.animation.core.*
import androidx.compose.runtime.*
import androidx.compose.ui.graphics.Color
import ru.aequicor.uikit.theme.Aurora

private val TailwindEase = CubicBezierEasing(0.4f, 0f, 0.2f, 1f)

@Composable
internal fun triggerTransition(isOpen: Boolean, isHovered: Boolean, disabled: Boolean): Pair<Color, Float> {
    val colors = Aurora.colors
    val triggerSurface = colors.surfaceContainer
    val containerColor by animateColorAsState(
        targetValue = if (isHovered && !disabled) {
            triggerSurface.copy(alpha = 0.6f)
        } else {
            triggerSurface
        },
        animationSpec = tween(durationMillis = 150, easing = TailwindEase),
        label = "dropdownTriggerBackground",
    )
    val chevronRotation by animateFloatAsState(
        targetValue = if (isOpen) 180f else 0f,
        animationSpec = tween(durationMillis = 200, easing = TailwindEase),
        label = "dropdownTriggerChevron",
    )

    return containerColor to chevronRotation
}
