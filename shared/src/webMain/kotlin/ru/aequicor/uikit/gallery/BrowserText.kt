package ru.aequicor.uikit.gallery

import androidx.compose.foundation.layout.Box
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalWindowInfo
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.viewinterop.HtmlElementView
import kotlinx.browser.document
import org.w3c.dom.HTMLElement
import ru.aequicor.uikit.primitives.BrowserTextLayer
import ru.aequicor.uikit.primitives.LocalBrowserText
import ru.aequicor.uikit.primitives.LocalCanvasText
import ru.aequicor.uikit.theme.Aurora

@Composable
fun BrowserGallery(content: @Composable () -> Unit) {
    // The viewport size in physical pixels is truncated by Compose at fractional DPR.
    // Match its host to the backing buffer instead of stretching the entire canvas.
    val size = LocalWindowInfo.current.containerSize
    val density = LocalDensity.current.density
    DisposableEffect(size, density) {
        val host = document.querySelector("compose-component") as? HTMLElement
        val originalWidth = host?.style?.width.orEmpty()
        val originalHeight = host?.style?.height.orEmpty()
        if (size.width > 0 && size.height > 0) {
            host?.style?.width = "${size.width / density}px"
            host?.style?.height = "${size.height / density}px"
        }
        onDispose {
            host?.style?.width = originalWidth
            host?.style?.height = originalHeight
        }
    }
    val layer = remember { HtmlTextLayer() }
    CompositionLocalProvider(LocalBrowserText provides layer, content = content)
}

private fun element(tag: String) = document.createElement(tag) as HTMLElement

private class HtmlTextLayer : BrowserTextLayer() {
    @Composable
    override fun Label(
        text: AnnotatedString, modifier: Modifier, style: TextStyle,
        overflow: TextOverflow, maxLines: Int,
    ) {
        val mono = Aurora.typography.code.fontFamily
        var layout by remember { mutableStateOf<TextLayoutResult?>(null) }
        val inCanvas = covers != 0 || LocalCanvasText.current
        val measured = layout?.takeIf {
            !inCanvas && !it.hasVisualOverflow && it.layoutInput.text.text == text.text
        }
        // Keep Compose's wrapping, selection, baselines and accessibility semantics.
        // Only the visible glyphs move to the browser.
        val clear = remember(text) {
            AnnotatedString(
                text.text,
                spanStyles = text.spanStyles.map { range ->
                    AnnotatedString.Range(range.item.copy(color = Color.Transparent), range.start, range.end)
                },
                paragraphStyles = text.paragraphStyles,
            )
        }
        Box(modifier, propagateMinConstraints = true) {
            Text(
                text = if (measured == null) text else clear, style = style,
                color = if (measured == null) style.color else Color.Transparent,
                maxLines = maxLines, overflow = overflow,
                onTextLayout = { layout = it },
            )
            if (measured != null) {
                HtmlElementView(
                    modifier = Modifier.matchParentSize(),
                    factory = {
                        element("div").apply {
                            className = "aurora-text"
                            setAttribute("aria-hidden", "true")
                        }
                    },
                    update = { it.render(text, measured, style, mono) },
                )
            }
        }
    }
}

private fun HTMLElement.render(text: AnnotatedString, layout: TextLayoutResult, base: TextStyle, mono: FontFamily?) {
    textContent = ""
    val density = layout.layoutInput.density
    fun HTMLElement.font(span: SpanStyle) {
        style.fontFamily = if (span.fontFamily == mono) "AuroraMono, monospace" else "AuroraInter, sans-serif"
        style.fontSize = "${span.fontSize.value * density.fontScale}px"
        style.fontWeight = (span.fontWeight?.weight ?: 400).toString()
        style.letterSpacing = if (span.letterSpacing.isSp) "${span.letterSpacing.value * density.fontScale}px" else "normal"
        val argb = span.color.toArgb().toUInt().toString(16).padStart(8, '0')
        style.color = "#" + argb.drop(2) + argb.take(2)
    }
    val normal = base.toSpanStyle()
    font(normal)
    for (i in 0 until layout.lineCount) {
        val start = layout.getLineStart(i)
        val end = layout.getLineEnd(i, visibleEnd = true)
        if (start >= end) continue
        val line = element("span")
        line.style.position = "absolute"
        line.style.left = "${layout.getLineLeft(i) / density.density}px"
        line.style.top = "${layout.getLineTop(i) / density.density}px"
        // Keep the CSS line box fractional. Dividing a snapped 27 px line by 1.25
        // would yield 21.6 instead of 22 CSS px and shift the baseline by a pixel.
        val height = if (base.lineHeight.isSp) base.lineHeight.value * density.fontScale
            else (layout.getLineBottom(i) - layout.getLineTop(i)) / density.density
        line.style.lineHeight = "${height}px"
        var offset = start
        // Aurora's syntax and inline-code spans are ordered, disjoint ranges.
        for (range in text.spanStyles) {
            if (range.start >= end) break
            val from = maxOf(offset, range.start)
            val to = minOf(end, range.end)
            if (from >= to) continue
            if (offset < from) line.appendChild(document.createTextNode(text.text.substring(offset, from)))
            line.appendChild(element("span").apply {
                font(normal.merge(range.item))
                textContent = text.text.substring(from, to)
            })
            offset = to
        }
        if (offset < end) line.appendChild(document.createTextNode(text.text.substring(offset, end)))
        appendChild(line)
    }
}
