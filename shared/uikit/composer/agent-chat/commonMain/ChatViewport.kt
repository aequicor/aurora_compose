package ru.aequicor.uikit.chat

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Paint
import androidx.compose.ui.graphics.layer.GraphicsLayer
import androidx.compose.ui.graphics.drawscope.DrawScope
import kotlin.math.ceil
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.BlurEffect
import androidx.compose.ui.graphics.TileMode
import androidx.compose.ui.graphics.rememberGraphicsLayer
import androidx.compose.ui.graphics.layer.drawLayer
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.unit.IntSize
import ru.aequicor.uikit.theme.Aurora
import ru.aequicor.uikit.theme.AuroraPalette
import androidx.compose.ui.layout.SubcomposeLayout
import androidx.compose.ui.layout.layout
import androidx.compose.ui.unit.dp

/** Local to a particular presentation. A child conversation cannot replace the parent's anchor. */
internal class ReadingPosition {
    val list = LazyListState()
    var following = true
    var previousBottom = 0
    var restored = false
}

/** Measure each island once, before the transcript. Real content padding keeps the first and last
 * lines clear, while intermediate lines can pass behind the controls without a hard panel seam. */
@Composable
internal fun ChatViewport(
    modifier: Modifier,
    header: @Composable ColumnScope.() -> Unit,
    footer: @Composable ColumnScope.() -> Unit,
    content: @Composable BoxScope.(top: Int, bottom: Int, height: Int) -> Unit,
) {
    SubcomposeLayout(modifier) { constraints ->
        val loose = constraints.copy(minHeight = 0)
        val top = subcompose("header") {
            Column(horizontalAlignment = Alignment.CenterHorizontally, content = header)
        }.single().measure(loose)
        val available = (constraints.maxHeight - top.height).coerceAtLeast(0)
        val bottom = subcompose("footer") {
            Column(horizontalAlignment = Alignment.CenterHorizontally, content = footer)
        }.single().measure(loose.copy(maxHeight = available))
        val history = subcompose("history") {
            Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                content(top.height, bottom.height, constraints.maxHeight)
            }
        }.single().measure(constraints)
        layout(history.width, history.height) {
            history.place(0, 0)
            top.place((history.width - top.width) / 2, 0, zIndex = 1f)
            bottom.place((history.width - bottom.width) / 2, history.height - bottom.height, zIndex = 1f)
        }
    }
}

// DisclosureViewport translates the list for one frame before the scroll offset catches up.
// Keep a header's worth of rows above the visible clip so this translation cannot expose
// the list's hard edge through the translucent toolbar. Transcript compensates for it
// with matching top content padding, preserving the scroll range and resting positions.
internal fun Modifier.historyHeadroom(header: Int): Modifier = if (header == 0) this else layout { measurable, constraints ->
    val feed = measurable.measure(constraints.copy(
        minHeight = constraints.minHeight + header,
        maxHeight = constraints.maxHeight + header,
    ))
    layout(feed.width, feed.height - header) { feed.placeRelative(0, -header) }
}

/** Both effects belong to the feed, below all floating controls, including the jump button. */
@Composable
internal fun Modifier.historyEdges(top: Int, bottom: Int): Modifier {
    if (top == 0 && bottom == 0) return this
    val history = rememberGraphicsLayer()
    val above = rememberGraphicsLayer()
    val below = rememberGraphicsLayer()
    // In monochrome the fade should only soften ink already behind the
    // controls. Empty space must stay the exact background color.
    val mist = Aurora.colors.chatComposer.copy(alpha = .48f)
    val fogBlend = if (Aurora.palette == AuroraPalette.Monochrome) BlendMode.SrcAtop else BlendMode.SrcOver
    return graphicsLayer { compositingStrategy = CompositingStrategy.Offscreen }.drawWithCache {
        val upper = top.toFloat().coerceIn(0f, size.height)
        val lower = (size.height - bottom).coerceIn(upper, size.height)
        val radius = 6.dp.toPx()
        val effect = BlurEffect(radius, radius, TileMode.Clamp)
        val supported = effect.isSupported()
        val add = Paint().apply { blendMode = BlendMode.Plus }
        fun band(start: Float, end: Float, layer: GraphicsLayer, atTop: Boolean): (DrawScope.() -> Unit)? {
            if (start >= end || size.width == 0f) return null
            val bounds = Rect(0f, start, size.width, end)
            val pad = ceil(radius * 3).toInt()
            val from = (start.toInt() - pad).coerceAtLeast(0)
            val until = (end.toInt() + pad).coerceAtMost(size.height.toInt())
            val region = IntSize(size.width.toInt(), until - from)
            fun gradient(distance: Float, color: Color) = if (atTop) {
                Brush.verticalGradient(listOf(color, Color.Transparent), (end - distance).coerceAtLeast(start), end)
            } else {
                Brush.verticalGradient(listOf(Color.Transparent, color), start, (start + distance).coerceAtMost(end))
            }
            val blend = gradient(32.dp.toPx(), Color.Black)
            val fog = if (atTop) Brush.verticalGradient(listOf(mist, Color.Transparent), start, minOf(end, start + 48.dp.toPx()))
                else Brush.verticalGradient(listOf(Color.Transparent, mist), maxOf(start, end - 48.dp.toPx()), end)
            if (supported) layer.renderEffect = effect
            return {
                clipRect(top = start, bottom = end) {
                    if (supported) {
                        layer.record(size = region) { translate(top = -from.toFloat()) { drawLayer(history) } }
                        // Crossfade the sharp and blurred copies with complementary alpha.
                        drawRect(blend, blendMode = BlendMode.DstOut)
                        val canvas = drawContext.canvas
                        canvas.saveLayer(bounds, add)
                        try {
                            translate(top = from.toFloat()) { drawLayer(layer) }
                            drawRect(blend, blendMode = BlendMode.DstIn)
                        } finally { canvas.restore() }
                    }
                    drawRect(fog, blendMode = fogBlend)
                }
            }
        }
        val header = band(0f, upper, above, true)
        val footer = band(lower, size.height, below, false)
        onDrawWithContent {
            if (supported) {
                history.record { this@onDrawWithContent.drawContent() }
                drawLayer(history)
            } else drawContent()
            header?.invoke(this)
            footer?.invoke(this)
        }
    }
}
