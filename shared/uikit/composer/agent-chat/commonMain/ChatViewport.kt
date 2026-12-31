package ru.aequicor.uikit.chat

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Paint
import androidx.compose.ui.unit.IntRect
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.SubcomposeLayout
import androidx.compose.ui.unit.dp

/** Local to a particular presentation. A child conversation cannot replace the parent's anchor. */
internal class ReadingPosition {
    val list = LazyListState()
    var following = true
    var previousBottom = 0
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
            top.place((history.width - top.width) / 2, 0)
            bottom.place((history.width - bottom.width) / 2, history.height - bottom.height)
        }
    }
}

/** Mask only moving content. The wallpaper and the opaque control faces never enter this layer. */
internal fun Modifier.historyEdges(top: Int, bottom: Int, bar: IntRect?): Modifier {
    // Keep the same layer when a disclosure first makes the transcript scrollable.
    // The mask must depend solely on a pixel's position relative to the islands.
    if (top == 0 && bottom == 0) return this
    return graphicsLayer { compositingStrategy = CompositingStrategy.Offscreen }.drawWithCache {
        val inset = 10.dp.toPx()
        val upper = if (top == 0) 0f else (top + inset).coerceAtMost(size.height)
        val lower = if (bottom == 0) size.height else (size.height - bottom - inset).coerceAtLeast(upper)
        val distance = 36.dp.toPx()
        val start = if (upper > 0f) Brush.verticalGradient(
            listOf(Color.Black, Color.Transparent), startY = (upper - distance).coerceAtLeast(0f), endY = upper,
        ) else null
        val end = if (lower < size.height) Brush.verticalGradient(
            listOf(Color.Black, Color.Transparent), startY = lower, endY = (lower + distance).coerceAtMost(size.height),
        ) else null
        // The floating settings occupy only part of the row. An outgoing
        // message moving beside the island must keep its ink throughout the lift.
        val mask = bar?.let {
            // Stay inside the horizontal gutter: moving a bubble alongside
            // the format button must not put its leading edge in the mask.
            val edge = 4.dp.toPx()
            val left = it.left - edge
            val right = it.right + edge
            Brush.horizontalGradient(
                0f to Color.Transparent, edge / (right - left + 2 * edge) to Color.Black,
                1f - edge / (right - left + 2 * edge) to Color.Black, 1f to Color.Transparent,
                startX = left - edge, endX = right + edge,
            )
        }
        val erase = Paint().apply { blendMode = BlendMode.DstOut }
        val topRegion = Rect(0f, 0f, size.width, upper)
        onDrawWithContent {
            drawContent()
            if (start != null && mask != null) {
                val canvas = drawContext.canvas
                canvas.saveLayer(topRegion, erase)
                drawRect(start, size = topRegion.size)
                drawRect(mask, size = topRegion.size, blendMode = BlendMode.DstIn)
                canvas.restore()
            } else if (start != null) drawRect(start, size = topRegion.size, blendMode = BlendMode.DstOut)
            if (end != null) drawRect(end, topLeft = Offset(0f, lower), size = Size(size.width, size.height - lower),
                blendMode = BlendMode.DstIn)
        }
    }
}
