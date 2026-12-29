package ru.aequicor.uikit.illustrations

import androidx.compose.foundation.Canvas
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Path
import kotlin.math.sin
import ru.aequicor.uikit.theme.Aurora

/** A responsive landscape drawn in the space provided by the caller. */
@Composable
fun AuroraBanner(modifier: Modifier = Modifier) {
    val colors = Aurora.colors
    val horizon = if (colors.isDark) colors.surfaceInset else colors.primary
    Canvas(modifier.clip(Aurora.shapes.large)) {
        val w = size.width
        val h = size.height
        val sky = if (colors.isDark) colors.onPrimary else colors.info
        drawRect(Brush.linearGradient(listOf(horizon, sky, colors.primaryContainer), Offset.Zero, Offset(w, h)))
        val glow = if (colors.isDark) colors.onPrimaryContainer else colors.onPrimary
        repeat(64) { index ->
            drawCircle(glow.copy(alpha = 0.26f + index % 4 / 9f), if (index % 7 == 0) 1.6f else 0.8f,
                Offset((index * 137 % 233) / 233f * w, (index * 47 % 97) / 155f * h))
        }
        drawCircle(glow.copy(alpha = .92f), h * .15f, Offset(w * .74f, h * .43f))
        repeat(4) { index ->
            val ridge = Path().apply {
                moveTo(0f, h)
                for (i in 0..120) {
                    val t = i / 120f
                    val y = .57f + .105f * index + .11f * sin(t * 8f + index) + .04f * sin(t * 19f - index)
                    lineTo(t * w, y * h)
                }
                lineTo(w, h)
                close()
            }
            drawPath(ridge, Brush.horizontalGradient(listOf(
                (if (index % 2 == 0) colors.info else colors.primaryContainer).copy(alpha = .46f),
                horizon.copy(alpha = .44f + index * .18f),
            )))
        }
    }
}
