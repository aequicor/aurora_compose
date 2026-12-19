package ru.aequicor.uikit.illustrations

import androidx.compose.foundation.Canvas
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.DrawScope
import ru.aequicor.uikit.theme.Aurora
import kotlin.math.PI
import kotlin.math.sin

@Composable
fun AuroraBlobs(modifier: Modifier = Modifier) {
    val colors = Aurora.colors
    val transition = rememberInfiniteTransition()
    val phase by transition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(9000, easing = LinearEasing)),
        label = "auroraBlobPhase",
    )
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
