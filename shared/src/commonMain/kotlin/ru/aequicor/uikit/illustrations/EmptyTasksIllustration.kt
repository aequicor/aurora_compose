package ru.aequicor.uikit.illustrations

import androidx.compose.foundation.Canvas
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.dp
import ru.aequicor.uikit.theme.Aurora

@Composable
fun EmptyTasksIllustration(modifier: Modifier = Modifier) {
    val colors = Aurora.colors
    Canvas(modifier = modifier) {
        val cardWidth = size.width * 0.62f
        val cardHeight = size.height * 0.72f
        val cardTopLeft = Offset(
            x = (size.width - cardWidth) / 2f,
            y = (size.height - cardHeight) / 2f,
        )
        val cornerRadius = CornerRadius(14.dp.toPx(), 14.dp.toPx())
        drawRoundRect(
            color = colors.surfaceContainer,
            topLeft = cardTopLeft,
            size = Size(cardWidth, cardHeight),
            cornerRadius = cornerRadius,
        )
        drawRoundRect(
            color = colors.border,
            topLeft = cardTopLeft,
            size = Size(cardWidth, cardHeight),
            cornerRadius = cornerRadius,
            style = Stroke(width = 1.dp.toPx()),
        )
        val rowStartX = cardTopLeft.x + 16.dp.toPx()
        val rowMaxWidth = cardWidth - 32.dp.toPx()
        listOf(0.28f, 0.46f, 0.64f).forEachIndexed { index, fraction ->
            val rowY = cardTopLeft.y + cardHeight * fraction
            drawCircle(
                color = colors.borderStrong,
                radius = 4.dp.toPx(),
                center = Offset(rowStartX + 4.dp.toPx(), rowY),
            )
            drawLine(
                color = colors.border,
                start = Offset(rowStartX + 16.dp.toPx(), rowY),
                end = Offset(
                    rowStartX + rowMaxWidth * (if (index == 1) 0.6f else 0.85f),
                    rowY,
                ),
                strokeWidth = 3.dp.toPx(),
                cap = StrokeCap.Round,
            )
        }
        val checkCenter = Offset(
            x = cardTopLeft.x + cardWidth - 2.dp.toPx(),
            y = cardTopLeft.y + 2.dp.toPx(),
        )
        drawCircle(
            color = colors.success,
            radius = 11.dp.toPx(),
            center = checkCenter,
        )
        drawLine(
            color = Color.White,
            start = Offset(checkCenter.x - 4.5.dp.toPx(), checkCenter.y),
            end = Offset(checkCenter.x - 1.dp.toPx(), checkCenter.y + 3.5.dp.toPx()),
            strokeWidth = 2.dp.toPx(),
            cap = StrokeCap.Round,
        )
        drawLine(
            color = Color.White,
            start = Offset(checkCenter.x - 1.dp.toPx(), checkCenter.y + 3.5.dp.toPx()),
            end = Offset(checkCenter.x + 5.dp.toPx(), checkCenter.y - 3.dp.toPx()),
            strokeWidth = 2.dp.toPx(),
            cap = StrokeCap.Round,
        )
    }
}
