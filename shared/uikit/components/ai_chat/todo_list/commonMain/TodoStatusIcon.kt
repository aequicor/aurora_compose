package ru.aequicor.uikit.components.ai_chat

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.dp
import ru.aequicor.uikit.icons.AuroraIcons
import ru.aequicor.uikit.motion.MorphStatus
import ru.aequicor.uikit.motion.progressArc
import ru.aequicor.uikit.theme.Aurora

@Composable
fun TodoStatusIcon(
    status: TodoStatus,
    progress: Float?,
    modifier: Modifier = Modifier,
) {
    val colors = Aurora.colors
    val mark: @Composable (TodoStatus) -> Unit = { currentStatus ->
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
    if (Aurora.motion.normal.inWholeMilliseconds == 0L) Box(modifier.size(20.dp)) { mark(status) }
    else MorphStatus(status, modifier.size(20.dp), mark)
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
    val (animatedProgress, rotationModifier) = if (Aurora.motion.normal.inWholeMilliseconds == 0L) {
        (progress ?: .68f) to Modifier
    } else progressArc(progress)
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
