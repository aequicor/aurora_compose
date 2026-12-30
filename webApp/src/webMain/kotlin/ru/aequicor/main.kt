package ru.aequicor

import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalWindowInfo
import androidx.compose.ui.window.ComposeViewport
import kotlin.math.ceil
import kotlinx.browser.document
import org.w3c.dom.HTMLElement
import ru.aequicor.uikit.theme.preloadAuroraFonts

@OptIn(ExperimentalComposeUiApi::class)
suspend fun main() {
    val fonts = preloadAuroraFonts()
    ComposeViewport {
        MatchCanvasPixels()
        CompositionLocalProvider(fonts) { App() }
    }
}

@Composable
private fun MatchCanvasPixels() {
    // Compose truncates the backing size to device pixels. Setting a fractional
    // CSS width still lets Chromium round the layer to a whole CSS pixel. Apply
    // the sub-pixel correction after layout, anchored to the input origin.
    val size = LocalWindowInfo.current.containerSize
    val density = LocalDensity.current.density
    DisposableEffect(size, density) {
        val style = (document.querySelector("compose-component") as? HTMLElement)?.style
        val originalWidth = style?.width.orEmpty()
        val originalHeight = style?.height.orEmpty()
        val originalTransform = style?.transform.orEmpty()
        if (style != null && size.width > 0 && size.height > 0) {
            val width = size.width / density
            val height = size.height / density
            val layoutWidth = ceil(width)
            val layoutHeight = ceil(height)
            // Below 100% zoom, adjacent viewport widths can share the same buffer.
            style.width = "${layoutWidth}px"
            style.height = "${layoutHeight}px"
            if (width != layoutWidth || height != layoutHeight) {
                style.transform = "scale(${width / layoutWidth}, ${height / layoutHeight})"
            }
        }
        onDispose {
            style?.width = originalWidth
            style?.height = originalHeight
            style?.transform = originalTransform
        }
    }
}
