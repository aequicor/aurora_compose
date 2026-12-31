package ru.aequicor.uikit.motion

import ru.aequicor.uikit.tokens.AuroraInternalApi
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.runtime.Composable
import ru.aequicor.uikit.theme.Aurora
import ru.aequicor.uikit.tokens.toMillisInt

@Composable
@AuroraInternalApi
fun fieldLabelLift(raised: Boolean): Float {
    LocalMotionFrame.current?.takeIf { it.scenario == "focus" }?.let { return it.progress }
    val target = if (raised) 1f else 0f
    val motion = Aurora.motion
    val lift = animateFloatAsState(target, tween(motion.fast.toMillisInt(), easing = motion.standardEasing), label = "labelLift")
    return lift.value
}
