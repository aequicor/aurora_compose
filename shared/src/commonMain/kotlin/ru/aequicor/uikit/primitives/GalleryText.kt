package ru.aequicor.uikit.primitives

import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.LocalTextStyle
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.takeOrElse
import androidx.compose.ui.layout.boundsInWindow
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow

/** Installed only by the browser gallery. All other hosts use Material text unchanged. */
internal abstract class BrowserTextLayer {
    var covers by mutableIntStateOf(0)
    val suggestionBounds = mutableStateMapOf<Any, Rect>()

    @Composable
    abstract fun Editor(
        layout: State<TextLayoutResult?>,
        style: TextStyle,
        singleLine: Boolean,
        maxLines: Int,
        cursor: Int,
        atTrailingBreak: Boolean,
        showText: Boolean,
        editor: @Composable () -> Unit,
    )

    @Composable
    abstract fun Label(
        text: AnnotatedString, modifier: Modifier, style: TextStyle,
        overflow: TextOverflow, maxLines: Int,
    )
}

internal val LocalBrowserText = compositionLocalOf<BrowserTextLayer?> { null }

// Suggestions can stay open throughout editing. Only switch text behind the panel to canvas.
@Composable
internal fun Modifier.suggestionOverlay(): Modifier {
    val layer = LocalBrowserText.current ?: return this
    val key = remember { Any() }
    DisposableEffect(layer, key) { onDispose { layer.suggestionBounds.remove(key) } }
    return onGloballyPositioned { layer.suggestionBounds[key] = it.boundsInWindow() }
}

@Composable
internal fun BrowserTextLayer.textCoverage(): Pair<Modifier, Boolean> {
    if (covers != 0 || LocalCanvasText.current) return Modifier to true
    if (suggestionBounds.isEmpty()) return Modifier to false
    var bounds by remember { mutableStateOf<Rect?>(null) }
    val observer = Modifier.onGloballyPositioned { bounds = it.boundsInWindow() }
    return observer to (bounds?.let { box -> suggestionBounds.values.any { it.overlaps(box) } } ?: true)
}

// Alpha and scale on a graphicsLayer do not apply to an HTML interop view.
internal val LocalCanvasText = compositionLocalOf { false }

/** Compose paints floating surfaces inside the canvas, below the browser's text layer. */
@Composable
internal fun CanvasOverlay() {
    val layer = LocalBrowserText.current ?: return
    DisposableEffect(layer) {
        layer.covers++
        onDispose { layer.covers-- }
    }
}

@Composable
internal fun GalleryText(
    text: String,
    modifier: Modifier = Modifier,
    color: Color = Color.Unspecified,
    style: TextStyle = LocalTextStyle.current,
    textAlign: TextAlign? = null,
    maxLines: Int = Int.MAX_VALUE,
    overflow: TextOverflow = TextOverflow.Clip,
) {
    val layer = LocalBrowserText.current
    if (layer == null) {
        Text(text, modifier, color = color, style = style, textAlign = textAlign, maxLines = maxLines, overflow = overflow)
    } else {
        GalleryText(AnnotatedString(text), modifier, color, style, textAlign, maxLines, overflow)
    }
}

@Composable
internal fun GalleryText(
    text: AnnotatedString,
    modifier: Modifier = Modifier,
    color: Color = Color.Unspecified,
    style: TextStyle = LocalTextStyle.current,
    textAlign: TextAlign? = null,
    maxLines: Int = Int.MAX_VALUE,
    overflow: TextOverflow = TextOverflow.Clip,
) {
    val layer = LocalBrowserText.current
    if (layer == null) {
        Text(text, modifier, color = color, style = style, textAlign = textAlign, maxLines = maxLines, overflow = overflow)
    } else {
        val ink = color.takeOrElse { style.color.takeOrElse { LocalContentColor.current } }
        layer.Label(text, modifier, style.copy(color = ink, textAlign = textAlign ?: style.textAlign), overflow, maxLines)
    }
}
