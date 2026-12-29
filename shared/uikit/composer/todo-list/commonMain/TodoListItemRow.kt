package ru.aequicor.uikit.components.todo

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.unit.dp
import ru.aequicor.uikit.motion.smoothContentSize
import ru.aequicor.uikit.motion.strikeThrough
import ru.aequicor.uikit.theme.Aurora

@Composable
internal fun TodoListItemRow(
    item: TodoItem,
    modifier: Modifier = Modifier,
) {
    val colors = Aurora.colors
    Row(
        modifier = modifier
            .fillMaxWidth()
            .smoothContentSize()
            .heightIn(min = 36.dp)
            .padding(horizontal = 6.dp, vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        TodoStatusIcon(status = item.status, progress = item.progress)
        Spacer(Modifier.width(10.dp))
        TodoTitle(item = item, modifier = Modifier.weight(1f))
        Box(Modifier.smoothContentSize(Alignment.CenterEnd)) {
            item.detail?.let { detail ->
                Text(detail, Modifier.padding(start = Aurora.spacing.small),
                    style = Aurora.typography.bodySmall, color = colors.textTertiary, maxLines = 1)
            }
        }
    }
}

@Composable
private fun TodoTitle(item: TodoItem, modifier: Modifier = Modifier) {
    val colors = Aurora.colors
    val isCompleted = item.status == TodoStatus.Completed
    val isCancelled = item.status == TodoStatus.Cancelled
    val strikeProgress = strikeThrough(isCompleted)
    val textColor = when {
        isCompleted -> colors.textSecondary
        isCancelled -> colors.textTertiary
        else -> colors.textPrimary
    }
    var layout by remember { mutableStateOf<TextLayoutResult?>(null) }
    Text(
        text = item.title,
        style = Aurora.typography.detail,
        color = textColor,
        onTextLayout = { layout = it },
        modifier = modifier
            .drawWithContent {
                drawContent()
                val lines = layout ?: return@drawWithContent
                if (strikeProgress <= 0.01f) return@drawWithContent
                for (line in 0 until lines.lineCount) {
                    val start = lines.getLineLeft(line)
                    val end = lines.getLineRight(line)
                    val y = (lines.getLineTop(line) + lines.getLineBottom(line)) / 2
                    drawLine(textColor, Offset(start, y), Offset(start + (end - start) * strikeProgress, y),
                        strokeWidth = 1.5.dp.toPx())
                }
            },
    )
}
