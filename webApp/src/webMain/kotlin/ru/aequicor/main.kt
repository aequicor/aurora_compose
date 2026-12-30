package ru.aequicor

import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalWindowInfo
import androidx.compose.ui.window.ComposeViewport
import kotlin.js.ExperimentalWasmJsInterop
import kotlin.math.ceil
import kotlinx.browser.document
import kotlinx.browser.window
import org.w3c.dom.HTMLElement
import org.w3c.dom.events.Event
import org.w3c.dom.events.EventTarget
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
        val originalRendering = style?.imageRendering.orEmpty()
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
        // The browser can keep magnifying after Compose stops increasing its
        // backing resolution. At that point density and size no longer change.
        val viewport = visualViewport()
        fun updateSampling() {
            val displayDensity = window.devicePixelRatio.toFloat() * viewportScale()
            style?.imageRendering = if (displayDensity > density) "auto" else "pixelated"
        }
        val onZoom: (Event) -> Unit = { updateSampling() }
        updateSampling()
        viewport?.addEventListener("resize", onZoom)
        onDispose {
            viewport?.removeEventListener("resize", onZoom)
            style?.imageRendering = originalRendering
            style?.width = originalWidth
            style?.height = originalHeight
            style?.transform = originalTransform
        }
    }
}

@OptIn(ExperimentalWasmJsInterop::class)
private fun visualViewport(): EventTarget? = js("window.visualViewport || null")

@OptIn(ExperimentalWasmJsInterop::class)
private fun viewportScale(): Float = js("window.visualViewport ? window.visualViewport.scale : 1")
