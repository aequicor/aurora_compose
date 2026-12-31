package ru.aequicor.uikit.components.ai_chat

import ru.aequicor.uikit.tokens.AuroraInternalApi
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.graphics.skiaCanvas
import org.jetbrains.skia.Canvas
import org.jetbrains.skia.FilterTileMode
import org.jetbrains.skia.ImageFilter

@Composable
@AuroraInternalApi
actual fun rememberPromptWallpaper(): PromptWallpaper? = null

internal actual fun Modifier.promptBackdropBlur(): Modifier = drawWithCache {
    val radius = 12f * density
    val backdrop = ImageFilter.makeBlur(radius, radius, FilterTileMode.CLAMP)
    val layer = Canvas.SaveLayerRec(backdrop = backdrop)
    onDrawBehind {
        drawIntoCanvas { canvas ->
            canvas.skiaCanvas.saveLayer(layer)
            canvas.skiaCanvas.restore()
        }
    }
}
