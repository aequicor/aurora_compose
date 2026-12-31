package ru.aequicor.uikit.primitives

import ru.aequicor.uikit.tokens.AuroraInternalApi
import androidx.compose.runtime.Composable
import androidx.compose.foundation.background
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageShader
import androidx.compose.ui.graphics.ShaderBrush
import androidx.compose.ui.graphics.TileMode
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import ru.aequicor.aurora.ai_chat.resources.Res
import ru.aequicor.aurora.ai_chat.resources.aurora_gradient
import ru.aequicor.aurora.ai_chat.resources.aurora_pattern
import kotlin.math.roundToInt
import org.jetbrains.compose.resources.imageResource
import ru.aequicor.uikit.theme.Aurora
import ru.aequicor.uikit.theme.AuroraPalette

/** The wallpaper belongs to the conversation plane, never to a floating surface. */
@Composable
@AuroraInternalApi
fun Modifier.chatBackdrop(solid: Color = Color.Unspecified): Modifier {
    if (solid != Color.Unspecified) return background(solid)
    val colors = Aurora.colors
    if (Aurora.palette == AuroraPalette.Monochrome) return background(colors.chatBackdrop)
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
