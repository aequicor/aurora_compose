package ru.aequicor.uikit.tokens

import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.Easing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.SpringSpec
import androidx.compose.animation.core.spring
import androidx.compose.runtime.Immutable
import kotlin.time.Duration
import kotlin.time.Duration.Companion.milliseconds

data class ControlPoints(val x1: Float, val y1: Float, val x2: Float, val y2: Float) {
    fun easing() = CubicBezierEasing(x1, y1, x2, y2)
}

object AuroraCurves {
    val standardEasing = ControlPoints(0.2f, 0f, 0f, 1f)
    val enterEasing = ControlPoints(0f, 0f, 0f, 1f)
    val exitEasing = ControlPoints(0.3f, 0f, 0.8f, 0.15f)
}

@Immutable
data class AuroraMotion(
    val fast: Duration = 140.milliseconds,
    val normal: Duration = 240.milliseconds,
    val slow: Duration = 400.milliseconds,
    val emphasized: Duration = 560.milliseconds,
    val standardEasing: Easing = AuroraCurves.standardEasing.easing(),
    val enterEasing: Easing = AuroraCurves.enterEasing.easing(),
    val exitEasing: Easing = AuroraCurves.exitEasing.easing(),
    val gentleSpring: SpringSpec<Float> = spring(
        dampingRatio = 0.9f,
        stiffness = Spring.StiffnessMediumLow,
    ),
    val bouncySpring: SpringSpec<Float> = spring(
        dampingRatio = Spring.DampingRatioMediumBouncy,
        stiffness = Spring.StiffnessMedium,
    ),
)

@AuroraInternalApi
fun Duration.toMillisInt(): Int = inWholeMilliseconds.toInt()
