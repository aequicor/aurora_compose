package ru.aequicor.uikit.gallery

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.ImageShader
import androidx.compose.ui.graphics.ShaderBrush
import androidx.compose.ui.graphics.TileMode
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import aurora_compose.shared.generated.resources.Res
import aurora_compose.shared.generated.resources.aurora_gradient
import aurora_compose.shared.generated.resources.aurora_pattern
import kotlin.math.roundToInt
import org.jetbrains.compose.resources.imageResource
import ru.aequicor.uikit.theme.Aurora

/** Heartbeat's chat artwork is confined to the agent example, away from UI and code samples. */
@Composable
internal fun Modifier.chatBackdrop(): Modifier {
    val colors = Aurora.colors
    val gradient = imageResource(Res.drawable.aurora_gradient)
    val pattern = imageResource(Res.drawable.aurora_pattern)
    return drawWithCache {
        val target = IntSize(size.width.roundToInt(), size.height.roundToInt())
        val tile = ShaderBrush(ImageShader(pattern, TileMode.Repeated, TileMode.Repeated))
        val tileScale = 640.dp.toPx() / pattern.width.coerceAtLeast(1)
        onDrawBehind {
            drawRect(colors.chatBackdrop)
            drawImage(gradient, dstSize = target, alpha = if (colors.isDark) 0.1f else 1f)
            scale(tileScale, pivot = Offset.Zero) {
                drawRect(tile, size = size / tileScale)
            }
        }
    }
}
