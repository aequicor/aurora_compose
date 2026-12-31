package ru.aequicor.uikit.components.ai_chat

import ru.aequicor.uikit.tokens.AuroraInternalApi
import android.os.Build
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.BlurEffect
import androidx.compose.ui.graphics.TileMode
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.layer.drawLayer
import androidx.compose.ui.graphics.rememberGraphicsLayer
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.dp

// A child Android Canvas cannot sample arbitrary content behind the view.
internal actual fun Modifier.promptBackdropBlur(): Modifier = this

@Composable
@AuroraInternalApi
actual fun rememberPromptWallpaper(): PromptWallpaper? {
    if (Build.VERSION.SDK_INT < 31) return null
    val wallpaper = rememberGraphicsLayer()
    val region = rememberGraphicsLayer()
    val radius = with(LocalDensity.current) { 12.dp.toPx() }
    return remember(wallpaper, region, radius) {
        var source by mutableStateOf(Offset.Zero)
        var origin by mutableStateOf(Offset.Zero)
        region.renderEffect = BlurEffect(radius, radius, TileMode.Clamp)
        PromptWallpaper(
            source = Modifier.onGloballyPositioned { source = it.positionInRoot() }.drawWithContent {
                wallpaper.record { this@drawWithContent.drawContent() }
                drawLayer(wallpaper)
            },
            blurred = Modifier.onGloballyPositioned { origin = it.positionInRoot() }.drawWithContent {
                val delta = source - origin
                region.record {
                    translate(delta.x, delta.y) { drawLayer(wallpaper) }
                }
                drawLayer(region)
                drawContent()
            },
        )
    }
}
