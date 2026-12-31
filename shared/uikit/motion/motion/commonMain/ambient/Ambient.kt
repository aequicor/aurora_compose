package ru.aequicor.uikit.motion

import ru.aequicor.uikit.tokens.AuroraInternalApi
import androidx.compose.animation.*
import androidx.compose.animation.core.*
import androidx.compose.runtime.*

@Composable
@AuroraInternalApi
fun ambientPhase(): Float {
    val transition = rememberInfiniteTransition()
    val phase by transition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(9000, easing = LinearEasing)),
        label = "auroraBlobPhase",
    )
    return phase
}
