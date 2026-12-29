package ru.aequicor.uikit.illustrations

import androidx.compose.foundation.Canvas
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.DrawScope
import kotlin.math.PI
import kotlin.math.sin
import ru.aequicor.uikit.motion.ambientPhase
import ru.aequicor.uikit.theme.Aurora

@Composable
fun AuroraBlobs(modifier: Modifier = Modifier) {
    val colors = Aurora.colors
    val phase = ambientPhase()
    Canvas(modifier = modifier) {
        if (size.width <= 0f || size.height <= 0f) return@Canvas
        val drift = sin(phase * 2f * PI).toFloat()
        drawBlob(
            color = colors.primary,
            center = Offset(size.width * (0.30f + 0.04f * drift), size.height * 0.38f),
            radius = size.height * 0.78f,
        )
        drawBlob(
            color = colors.info,
            center = Offset(size.width * 0.72f, size.height * (0.30f - 0.05f * drift)),
            radius = size.height * 0.62f,
        )
        drawBlob(
            color = colors.success,
            center = Offset(size.width * (0.50f - 0.03f * drift), size.height * 0.88f),
            radius = size.height * 0.55f,
        )
    }
}

private fun DrawScope.drawBlob(color: Color, center: Offset, radius: Float) {
    drawCircle(
        brush = Brush.radialGradient(
            colors = listOf(color.copy(alpha = 0.55f), color.copy(alpha = 0f)),
            center = center,
            radius = radius,
        ),
        radius = radius,
        center = center,
    )
}
