package ru.aequicor.uikit.primitives

import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.LocalTextStyle
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.takeOrElse
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow

/** Installed only by the browser gallery. All other hosts use Material text unchanged. */
internal abstract class BrowserTextLayer {
    var covers by mutableIntStateOf(0)
    val useCanvas: Boolean
        @Composable get() = covers != 0 || LocalCanvasText.current

    @Composable
    abstract fun popupMask(shape: Shape, opacity: () -> Float): Modifier

    @Composable
    abstract fun MenuText(shape: Shape, opacity: () -> Float, content: @Composable (Modifier) -> Unit)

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

/** Hide only the browser glyphs covered by a floating panel on the canvas. */
@Composable
internal fun Modifier.popupMask(shape: Shape, opacity: () -> Float = { 1f }): Modifier =
    then(LocalBrowserText.current?.popupMask(shape, opacity) ?: Modifier)

/** A popup needs its own glyph layer, outside the mask hiding the page behind it. */
@Composable
internal fun MenuTextLayer(shape: Shape, opacity: () -> Float, content: @Composable (Modifier) -> Unit) {
    val layer = LocalBrowserText.current
    if (layer == null) content(Modifier) else layer.MenuText(shape, opacity, content)
}

internal val LocalMenuTextAlpha = compositionLocalOf { 1f }

// Alpha and scale on a graphicsLayer do not apply to an HTML interop view.
internal val LocalCanvasText = compositionLocalOf { false }

/** Reserve a full-page canvas fallback for modal surfaces with a scrim. */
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
