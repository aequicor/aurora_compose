package ru.aequicor.uikit.components.todo

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import ru.aequicor.uikit.theme.Aurora
import ru.aequicor.uikit.tokens.toMillisInt

@Composable
internal fun TodoListItemRow(
    item: TodoItem,
    modifier: Modifier = Modifier,
) {
    val colors = Aurora.colors
    Row(
        modifier = modifier
            .fillMaxWidth()
            .heightIn(min = 36.dp)
            .padding(horizontal = 6.dp, vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        TodoStatusIcon(status = item.status, progress = item.progress)
        Spacer(Modifier.width(10.dp))
        TodoTitle(item = item, modifier = Modifier.weight(1f))
        item.detail?.let { detail ->
            Spacer(Modifier.width(8.dp))
            Text(
                text = detail,
                style = Aurora.typography.bodySmall,
                color = colors.textTertiary,
                maxLines = 1,
            )
        }
    }
}

@Composable
private fun TodoTitle(item: TodoItem, modifier: Modifier = Modifier) {
    val colors = Aurora.colors
    val motion = Aurora.motion
    val isCompleted = item.status == TodoStatus.Completed
    val isCancelled = item.status == TodoStatus.Cancelled
    val strikeProgress by animateFloatAsState(
        targetValue = if (isCompleted) 1f else 0f,
        animationSpec = tween(
            durationMillis = motion.slow.toMillisInt(),
            delayMillis = 60,
            easing = motion.standardEasing,
        ),
        label = "strikeProgress",
    )
    val textColor = when {
        isCompleted -> colors.textSecondary
        isCancelled -> colors.textTertiary
        else -> colors.textPrimary
    }
    Text(
        text = item.title,
        style = Aurora.typography.detail,
        color = textColor,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
        modifier = modifier
            .drawWithContent {
                drawContent()
                if (strikeProgress > 0.01f) {
                    drawLine(
                        color = textColor,
                        start = Offset(0f, size.height / 2),
                        end = Offset(size.width * strikeProgress, size.height / 2),
                        strokeWidth = 1.5.dp.toPx(),
                    )
                }
            },
    )
}
