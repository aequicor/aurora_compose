package ru.aequicor.uikit.gallery

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.layout.boundsInWindow
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalWindowInfo
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.toSize
import androidx.compose.ui.viewinterop.HtmlElementView
import kotlin.js.ExperimentalWasmJsInterop
import kotlin.math.ceil
import kotlinx.browser.document
import org.w3c.dom.Element
import org.w3c.dom.HTMLElement
import org.w3c.dom.events.Event
import ru.aequicor.uikit.primitives.BrowserTextLayer
import ru.aequicor.uikit.primitives.LocalBrowserText
import ru.aequicor.uikit.primitives.LocalMenuTextAlpha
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
    // Keep the same compositing layer across popup transitions and viewport resizes.
    // With no panels the mask is white and the entire text layer is visible.
    DisposableEffect(layer) {
        document.querySelector("compose-component")?.appendChild(layer.svg)
        onDispose { layer.svg.remove() }
    }
    CompositionLocalProvider(LocalBrowserText provides layer, content = content)
}

private fun element(tag: String) = document.createElement(tag) as HTMLElement

private fun svgElement(tag: String) = document.createElementNS("http://www.w3.org/2000/svg", tag)

private fun viewportMask(name: String) = svgElement("mask").apply {
    id = name
    setAttribute("maskUnits", "userSpaceOnUse")
    setAttribute("x", "0")
    setAttribute("y", "0")
    setAttribute("width", "100%")
    setAttribute("height", "100%")
}

private val LocalMenuHost = compositionLocalOf<HTMLElement?> { null }

private class HtmlTextLayer : BrowserTextLayer() {
    private var nextId = 0
    private val menuMasks = mutableListOf<Element>()
    private val mask = viewportMask("aurora-popup-mask").apply {
        appendChild(svgElement("rect").apply {
            setAttribute("width", "100%")
            setAttribute("height", "100%")
            setAttribute("fill", "white")
        })
    }
    val svg = svgElement("svg").apply {
        setAttribute("class", "aurora-popup-defs")
        setAttribute("aria-hidden", "true")
        appendChild(mask)
    }

    @Composable
    override fun popupMask(shape: Shape, opacity: () -> Float): Modifier =
        panelMask(shape, opacity, null)

    @Composable
    override fun MenuText(shape: Shape, opacity: () -> Float, content: @Composable (Modifier) -> Unit) {
        val host = remember {
            element("div").apply {
                className = "aurora-menu-layer"
                setAttribute("aria-hidden", "true")
            }
        }
        val modifier = panelMask(shape, opacity, host)
        CompositionLocalProvider(LocalMenuHost provides host) { content(modifier) }
    }

    @Composable
    private fun panelMask(shape: Shape, opacity: () -> Float, host: HTMLElement?): Modifier {
        val density = LocalDensity.current
        val panel = remember { svgElement("rect").apply { id = "aurora-panel-${nextId++}" } }
        // Reuse one animated outline: black hides the page and lower menus,
        // white reveals only this menu's glyphs, including during scrolling.
        fun outline(fill: String) = svgElement("use").apply {
            setAttribute("href", "#${panel.id}")
            setAttribute("fill", fill)
        }
        DisposableEffect(panel, host) {
            mask.appendChild(panel)
            val cutouts = menuMasks.map { it.appendChild(outline("black")) }
            val ownMask = host?.let {
                viewportMask("${panel.id}-text").apply {
                    appendChild(outline("white"))
                    menuMasks.add(this)
                    svg.appendChild(this)
                    host.style.setProperty("mask", "url(#$id)")
                    svg.parentNode?.appendChild(host)
                }
            }
            onDispose {
                host?.remove()
                if (ownMask != null) {
                    menuMasks.remove(ownMask)
                    ownMask.remove()
                }
                cutouts.forEach { it.parentNode?.removeChild(it) }
                panel.remove()
            }
        }
        val alpha = opacity()
        SideEffect { panel.setAttribute("opacity", alpha.toString()) }
        return Modifier.onGloballyPositioned { coordinates ->
            val bounds = coordinates.boundsInWindow()
            val scale = bounds.width / coordinates.size.width.coerceAtLeast(1)
            val radius = (shape as? RoundedCornerShape)?.topStart?.toPx(coordinates.size.toSize(), density) ?: 0f
            panel.setAttribute("x", (bounds.left / density.density).toString())
            panel.setAttribute("y", (bounds.top / density.density).toString())
            panel.setAttribute("width", (bounds.width / density.density).toString())
            panel.setAttribute("height", (bounds.height / density.density).toString())
            panel.setAttribute("rx", (radius * scale / density.density).toString())
        }
    }

    @Composable
    override fun Label(
        text: AnnotatedString, modifier: Modifier, style: TextStyle,
        overflow: TextOverflow, maxLines: Int,
    ) {
        val mono = Aurora.typography.code.fontFamily
        // Material's default face may differ from the Inter used by the HTML layer.
        val measuredStyle = if (style.fontFamily == mono) style else style.copy(
            fontFamily = Aurora.typography.body.fontFamily,
            platformStyle = Aurora.typography.body.platformStyle,
        )
        var layout by remember { mutableStateOf<TextLayoutResult?>(null) }
        val menu = LocalMenuHost.current
        val inCanvas = menu == null && useCanvas
        val measured = layout?.takeIf {
            val singleLineMenu = menu != null && maxLines == 1 && overflow == TextOverflow.Ellipsis
            !inCanvas && (!it.hasVisualOverflow || singleLineMenu) && it.layoutInput.text.text == text.text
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
                text = if (measured == null) text else clear, style = measuredStyle,
                color = if (measured == null) style.color else Color.Transparent,
                maxLines = maxLines, overflow = overflow,
                onTextLayout = { layout = it },
            )
            if (measured != null) {
                if (menu == null) {
                    HtmlGlyphs(Modifier.matchParentSize()) { render(text, measured, style, mono) }
                } else {
                    MenuGlyphs(Modifier.matchParentSize(), menu, text, measured, style, mono)
                }
            }
        }
    }

    @Composable
    override fun Editor(
        layout: State<TextLayoutResult?>,
        style: TextStyle,
        singleLine: Boolean,
        maxLines: Int,
        cursor: Int,
        atTrailingBreak: Boolean,
        showText: Boolean,
        editor: @Composable () -> Unit,
    ) {
        val scroll = rememberScrollState()
        val density = LocalDensity.current
        val mono = Aurora.typography.code.fontFamily
        val viewport = if (singleLine) Modifier.horizontalScroll(scroll) else {
            val limit = with(density) { style.lineHeight.toDp() * maxLines }
            Modifier.heightIn(max = limit).verticalScroll(scroll)
        }
        Box(Modifier.fillMaxWidth().then(viewport), propagateMinConstraints = true) {
            editor()
            if (showText) {
                HtmlGlyphs(Modifier.matchParentSize(), editable = true) {
                    // TextLayoutResult already contains the visual transformation (including password masks).
                    val result = layout.value
                    if (result == null) textContent = ""
                    else render(result.layoutInput.text, result, style, mono)
                }
            }
        }

        if (atTrailingBreak) PreserveTrailingBreak()

        // A keyboard-only selection change does not necessarily trigger a new text layout.
        val result = layout.value ?: return
        val rect = result.getCursorRect(cursor.coerceIn(0, result.layoutInput.text.length))
        val start = if (singleLine) rect.left else rect.top
        val end = if (singleLine) rect.right + with(density) { 2.dp.toPx() } else rect.bottom
        LaunchedEffect(start, end, scroll.viewportSize) {
            val extent = scroll.viewportSize
            if (extent > 0) {
                if (start < scroll.value) scroll.scrollTo(start.toInt())
                else if (end > scroll.value + extent) scroll.scrollTo(ceil(end - extent).toInt())
            }
        }
    }
}

// A regular HtmlElementView lives under the page mask, so menu text needs
// a separate, non-interactive host in window coordinates.
@Composable
private fun MenuGlyphs(
    modifier: Modifier,
    host: HTMLElement,
    text: AnnotatedString,
    layout: TextLayoutResult,
    style: TextStyle,
    mono: FontFamily?,
) {
    val density = LocalDensity.current.density
    val alpha = LocalMenuTextAlpha.current
    val label = remember { element("div").apply { className = "aurora-menu-label" } }
    DisposableEffect(host, label, text, layout, style, mono, alpha) {
        label.render(text, layout, style, mono)
        label.style.opacity = alpha.toString()
        host.appendChild(label)
        onDispose { label.remove() }
    }
    Spacer(modifier.onGloballyPositioned { coordinates ->
        val bounds = coordinates.boundsInWindow(clipBounds = false)
        val scale = bounds.width / coordinates.size.width.coerceAtLeast(1)
        label.style.left = "${bounds.left / density}px"
        label.style.top = "${bounds.top / density}px"
        label.style.width = "${coordinates.size.width / density}px"
        label.style.height = "${coordinates.size.height / density}px"
        label.style.transform = if (scale == 1f) "none" else "scale($scale)"
    })
}

// Chromium can normalize a caret after the last newline to the preceding line.
// Forward this one insertion without a DOM target range so Compose uses its own
// selection. Leave IME, deletion, paste and every other cursor position alone.
@Composable
private fun PreserveTrailingBreak() {
    DisposableEffect(Unit) {
        val root = document.querySelector("compose-component")?.firstElementChild?.shadowRoot
        val listener: (Event) -> Unit = { useEditorSelectionAfterBreak(it) }
        root?.addEventListener("beforeinput", listener, true)
        onDispose { root?.removeEventListener("beforeinput", listener, true) }
    }
}

@OptIn(ExperimentalWasmJsInterop::class)
private fun useEditorSelectionAfterBreak(event: Event): Unit = js("""
    {
        const field = event.target;
        if (!event.isTrusted || !event.cancelable || event.isComposing ||
            event.inputType !== "insertText" || !event.data ||
            !event.getTargetRanges || !field.matches("div.compose-backing-field")) return;
        const range = event.getTargetRanges()[0];
        if (!range || !range.collapsed || range.startContainer !== field.firstChild ||
            range.startOffset !== field.textContent.length - 1 ||
            !field.textContent.endsWith("\n")) return;
        event.preventDefault();
        event.stopPropagation();
        field.dispatchEvent(new InputEvent("beforeinput", {
            inputType: "insertText", data: event.data, bubbles: true, cancelable: true
        }));
    }
""")

@Composable
private fun HtmlGlyphs(
    modifier: Modifier,
    editable: Boolean = false,
    render: HTMLElement.() -> Unit,
) {
    HtmlElementView(
        modifier = modifier,
        factory = {
            element("div").apply {
                className = if (editable) "aurora-text aurora-editor" else "aurora-text"
                setAttribute("aria-hidden", "true")
            }
        },
        update = { it.render() },
    )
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
        val ellipsized = layout.isLineEllipsized(i)
        val end = if (ellipsized) layout.getLineEnd(i) else layout.getLineEnd(i, visibleEnd = true)
        if (start >= end) continue
        val line = element("span")
        line.style.position = "absolute"
        if (ellipsized) {
            line.style.width = "100%"
            line.style.setProperty("overflow", "hidden")
            line.style.setProperty("text-overflow", "ellipsis")
        }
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
