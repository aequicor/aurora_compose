package ru.aequicor.uikit.gallery.demos

import androidx.compose.animation.core.TargetBasedAnimation
import androidx.compose.animation.core.VectorConverter
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.size
import androidx.compose.material3.LocalContentColor
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.dp
import ru.aequicor.uikit.gallery.Token
import ru.aequicor.uikit.motion.MenuEaseOut
import ru.aequicor.uikit.theme.Aurora

@Composable
internal fun MotionTokenVisual(token: Token) {
    val ink = LocalContentColor.current
    val motion = Aurora.motion
    if (token == Token.Fast || token == Token.Slow) {
        val duration = if (token == Token.Fast) motion.fast else motion.slow
        val longest = maxOf(motion.fast, motion.slow, motion.emphasized)
        val fraction = if (longest.isPositive()) (duration / longest).toFloat() else 0f
        Canvas(Modifier.size(36.dp, 16.dp)) {
            val start = Offset(0f, center.y)
            val end = Offset(size.width, center.y)
            drawLine(ink.copy(alpha = .25f), start, end, 3.dp.toPx(), StrokeCap.Round)
            drawLine(ink, start, end.copy(x = size.width * fraction), 3.dp.toPx(), StrokeCap.Round)
        }
        return
    }
    val spring = remember(motion.gentleSpring) {
        TargetBasedAnimation(motion.gentleSpring, Float.VectorConverter, 0f, 1f)
    }
    Canvas(Modifier.size(36.dp, 18.dp)) {
        val curve = Path().apply {
            moveTo(0f, size.height)
            for (i in 1..36) {
                val t = i / 36f
                val value = if (token == Token.Menu) MenuEaseOut.transform(t)
                    else spring.getValueFromNanos(spring.durationNanos * i / 36)
                lineTo(size.width * t, size.height * (1f - value))
            }
        }
        drawPath(curve, ink, style = Stroke(1.5.dp.toPx(), cap = StrokeCap.Round))
    }
}
