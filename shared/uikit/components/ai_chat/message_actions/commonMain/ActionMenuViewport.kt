package ru.aequicor.uikit.components.ai_chat

import androidx.compose.foundation.ScrollState
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.verticalScroll
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.layout.layout
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp

private val MenuInset = 4.dp

/** Keep the first/last visible command clear of the rounded corners. Match the
 * single-line item metrics and let taller, wrapped labels scroll naturally. */
internal fun Modifier.commandMenuHeight(touch: Boolean, lineHeight: TextUnit) = layout { measurable, limits ->
    val available = minOf(limits.maxHeight, 340.dp.roundToPx())
    val minimum = if (touch) 36.dp else 20.dp
    val label = if (lineHeight.isSp) lineHeight.roundToPx() else 0
    val row = maxOf(minimum.roundToPx(), label) + 2 * 6.dp.roundToPx()
    val inset = 2 * MenuInset.roundToPx()
    val count = ((available - inset) / row).coerceAtLeast(1)
    val height = minOf(available, inset + count * row).coerceAtLeast(limits.minHeight)
    val child = measurable.measure(limits.copy(maxHeight = height))
    layout(child.width, child.height) { child.place(0, 0) }
}

/** The thumb sits in the existing gutter, never narrowing the hit area. Read
 * scroll position during drawing only, including when keyboard focus moves. */
internal fun Modifier.commandMenuScroll(scroll: ScrollState, ink: Color): Modifier =
    drawWithContent {
        drawContent()
        val range = scroll.maxValue
        val viewport = scroll.viewportSize.toFloat()
        if (viewport > 0f && range in 1 until Int.MAX_VALUE) {
            val length = (viewport * viewport / (viewport + range)).coerceIn(minOf(20.dp.toPx(), viewport), viewport)
            val y = (size.height - viewport) / 2 + (viewport - length) * (scroll.value.toFloat() / range)
            val x = if (layoutDirection == LayoutDirection.Ltr) size.width - 2.dp.toPx() else 2.dp.toPx()
            drawLine(ink, Offset(x, y), Offset(x, y + length), 2.dp.toPx(), cap = StrokeCap.Round)
        }
    }.padding(MenuInset).verticalScroll(scroll)
