package ru.aequicor.uikit.tokens

import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.Easing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.SpringSpec
import androidx.compose.animation.core.spring
import androidx.compose.runtime.Immutable
import kotlin.time.Duration
import kotlin.time.Duration.Companion.milliseconds

@Immutable
data class AuroraMotion(
    val fast: Duration = 140.milliseconds,
    val normal: Duration = 240.milliseconds,
    val slow: Duration = 400.milliseconds,
    val emphasized: Duration = 560.milliseconds,
    val standardEasing: Easing = CubicBezierEasing(0.2f, 0f, 0f, 1f),
    val enterEasing: Easing = CubicBezierEasing(0f, 0f, 0f, 1f),
    val exitEasing: Easing = CubicBezierEasing(0.3f, 0f, 0.8f, 0.15f),
    val gentleSpring: SpringSpec<Float> = spring(
        dampingRatio = 0.9f,
        stiffness = Spring.StiffnessMediumLow,
    ),
    val bouncySpring: SpringSpec<Float> = spring(
        dampingRatio = Spring.DampingRatioMediumBouncy,
        stiffness = Spring.StiffnessMedium,
    ),
)

internal fun Duration.toMillisInt(): Int = inWholeMilliseconds.toInt()
