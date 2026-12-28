package ru.aequicor.uikit.components.todo

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.dp
import ru.aequicor.uikit.icons.AuroraIcons
import ru.aequicor.uikit.theme.Aurora
import ru.aequicor.uikit.tokens.toMillisInt

@Composable
fun TodoStatusIcon(
    status: TodoStatus,
    progress: Float?,
    modifier: Modifier = Modifier,
) {
    val colors = Aurora.colors
    val motion = Aurora.motion
    AnimatedContent(
        targetState = status,
        modifier = modifier.size(20.dp),
        transitionSpec = {
            (scaleIn(motion.gentleSpring) + fadeIn(tween(motion.fast.toMillisInt()))) togetherWith
                (scaleOut(targetScale = 0.6f, animationSpec = tween(motion.fast.toMillisInt())) +
                    fadeOut(tween(motion.fast.toMillisInt())))
        },
        label = "todoStatusIcon",
    ) { currentStatus ->
        when (currentStatus) {
            TodoStatus.Pending -> PendingMark(color = colors.textTertiary)
            TodoStatus.InProgress -> ProgressMark(progress = progress, color = colors.success)
            TodoStatus.Completed -> DecisionMark(
                backgroundColor = colors.success,
                icon = AuroraIcons.Check,
            )
            TodoStatus.Cancelled -> DecisionMark(
                backgroundColor = colors.danger.copy(alpha = 0.15f),
                iconTint = colors.danger,
                icon = AuroraIcons.Close,
            )
        }
    }
}

@Composable
private fun PendingMark(color: Color) {
    Canvas(Modifier.fillMaxSize()) {
        drawCircle(
            color = color,
            radius = size.minDimension / 2 - 1.dp.toPx(),
            style = Stroke(
                width = 1.5.dp.toPx(),
                pathEffect = PathEffect.dashPathEffect(floatArrayOf(3f, 3f)),
            ),
        )
    }
}

@Composable
private fun ProgressMark(progress: Float?, color: Color) {
    val motion = Aurora.motion
    val isIndeterminate = progress == null
    val animatedProgress by animateFloatAsState(
        targetValue = progress ?: 0.68f,
        animationSpec = tween(motion.slow.toMillisInt(), easing = motion.standardEasing),
        label = "todoProgress",
    )
    val rotationTransition = rememberInfiniteTransition()
    val rotation by rotationTransition.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(tween(1100, easing = LinearEasing)),
        label = "todoIndeterminateRotation",
    )
    val rotationModifier = if (isIndeterminate) {
        Modifier.graphicsLayer { rotationZ = rotation }
    } else {
        Modifier
    }
    Canvas(Modifier.fillMaxSize().then(rotationModifier)) {
        val stroke = 2.dp.toPx()
        val radius = size.minDimension / 2 - stroke
        drawCircle(
            color = color.copy(alpha = 0.18f),
            radius = radius,
        )
        drawArc(
            color = color,
            startAngle = -90f,
            sweepAngle = 360f * animatedProgress,
            useCenter = false,
            style = Stroke(width = stroke, cap = StrokeCap.Round),
            topLeft = Offset(
                size.width / 2 - radius,
                size.height / 2 - radius,
            ),
            size = Size(radius * 2, radius * 2),
        )
    }
}

@Composable
private fun DecisionMark(
    backgroundColor: Color,
    icon: ImageVector,
    iconTint: Color = Aurora.colors.onSuccess,
) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(backgroundColor, CircleShape),
        contentAlignment = Alignment.Center,
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = iconTint,
            modifier = Modifier.size(12.dp),
        )
    }
}
