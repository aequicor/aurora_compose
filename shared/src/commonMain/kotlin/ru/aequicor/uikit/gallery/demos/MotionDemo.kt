package ru.aequicor.uikit.gallery.demos

import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.unit.dp
import ru.aequicor.uikit.theme.Aurora
import ru.aequicor.uikit.tokens.AuroraStrings
import ru.aequicor.uikit.tokens.toMillisInt

@Composable
fun MotionDemo(modifier: Modifier = Modifier) {
    val colors = Aurora.colors
    val motion = Aurora.motion
    val spacing = Aurora.spacing
    var isDotRight by remember { mutableStateOf(false) }
    val dotProgress by animateFloatAsState(
        targetValue = if (isDotRight) 1f else 0f,
        animationSpec = motion.bouncySpring,
        label = "motionDemoDot",
    )
    val pulseTransition = rememberInfiniteTransition()
    Column(
        modifier = modifier,
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(spacing.large),
    ) {
        BoxWithConstraints(
            modifier = Modifier
                .fillMaxWidth(0.85f)
                .height(30.dp)
                .background(colors.surfaceInset, Aurora.shapes.pill)
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                ) {
                    isDotRight = !isDotRight
                },
        ) {
            val travel = maxWidth - 26.dp
            Box(
                modifier = Modifier
                    .offset(x = travel * dotProgress)
                    .size(22.dp)
                    .background(colors.primary, CircleShape)
                    .align(Alignment.CenterStart),
            )
        }
        Row(horizontalArrangement = Arrangement.spacedBy(spacing.medium)) {
            listOf(motion.fast, motion.normal, motion.slow).forEach { duration ->
                val pulse by pulseTransition.animateFloat(
                    initialValue = 0.7f,
                    targetValue = 1.3f,
                    animationSpec = infiniteRepeatable(
                        tween(duration.toMillisInt(), easing = motion.standardEasing),
                    ),
                    label = "motionDemoPulse",
                )
                Box(
                    modifier = Modifier
                        .size(14.dp)
                        .graphicsLayer {
                            scaleX = pulse
                            scaleY = pulse
                        }
                        .background(colors.success, CircleShape),
                )
            }
        }
        Text(
            text = AuroraStrings.Speeds.text,
            style = Aurora.typography.caption,
            color = colors.textTertiary,
        )
    }
}
