package ru.aequicor.uikit.motion

import ru.aequicor.uikit.tokens.AuroraInternalApi
import androidx.compose.animation.*
import androidx.compose.animation.core.*
import androidx.compose.runtime.*
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.Dp

private val TailwindEase = CubicBezierEasing(0.4f, 0f, 0.2f, 1f)

@Composable
@AuroraInternalApi
fun triggerInset(target: Dp): Dp {
    val inset by animateDpAsState(target, tween(150, easing = TailwindEase), label = "dropdownTriggerInset")
    return inset
}

@Composable
@AuroraInternalApi
fun triggerTransition(isOpen: Boolean, surface: Color): Pair<Color, Float> {
    val containerColor by animateColorAsState(
        targetValue = surface,
        animationSpec = tween(durationMillis = 150, easing = TailwindEase),
        label = "dropdownTriggerBackground",
    )
    val chevronRotation by animateFloatAsState(
        targetValue = if (isOpen) 180f else 0f,
        animationSpec = tween(durationMillis = 200, easing = TailwindEase),
        label = "dropdownTriggerChevron",
    )

    val frame = LocalMotionFrame.current
    return containerColor to if (frame == null) chevronRotation else (frame.properties["alpha"] ?: 1f) * 180f
}
