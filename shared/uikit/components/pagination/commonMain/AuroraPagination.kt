package ru.aequicor.uikit.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsHoveredAsState
import androidx.compose.foundation.layout.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.*
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.*
import ru.aequicor.getPlatform
import ru.aequicor.uikit.i18n.controls.AuroraStrings as S
import ru.aequicor.uikit.motion.ControlMotion
import ru.aequicor.uikit.primitives.auroraClickable
import ru.aequicor.uikit.primitives.keyboardFocusRing
import ru.aequicor.uikit.theme.Aurora
import ru.aequicor.uikit.theme.LocalAuroraPreferences

/** Pages are one-based. The caller owns the current page. */
@Composable
fun AuroraPagination(
    page: Int,
    pageCount: Int,
    onPageChange: (Int) -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
) {
    require(pageCount > 0 && page in 1..pageCount) { "Expected page in 1..pageCount" }
    val touch = LocalAuroraPreferences.current.touchLayout ?: getPlatform().usesTouchLayout
    val minimum = if (touch) 48.dp else 36.dp
    val type = Aurora.typography.label
    val metrics = rememberTextMeasurer().measure("8".repeat(pageCount.toString().length), type)
    val slot = with(LocalDensity.current) { maxOf(minimum, metrics.size.width.toDp() + 12.dp, metrics.size.height.toDp() + 8.dp) }
    val colors = Aurora.colors
    val shape = Aurora.shapes.pill
    BoxWithConstraints(modifier, contentAlignment = Alignment.Center) {
        val capacity = listOf(7, 5, 3, 1).firstOrNull { maxWidth >= slot * (it + 2) } ?: 1
        val pages = pageWindow(page, pageCount, capacity)
        val width = minOf(slot, maxWidth / (pages.size + 2))
        val marker by ControlMotion.thumb(width * (1 + pages.indexOf(page)))
        Box(Modifier.background(colors.surfaceInset, shape)) {
            Box(Modifier.offset { IntOffset(marker.roundToPx(), 0) }.size(width, slot).padding(2.dp)
                .testTag("pagination-marker").background(colors.primaryContainer, shape))
            Row {
                val cell = Modifier.size(width, slot)
                PageCell(cell, S.PagerBack.text, enabled && page > 1, direction = -1) { onPageChange(page - 1) }
                pages.forEachIndexed { index, number ->
                    if (number == null) {
                        val direction = if (index == 1) -1 else 1
                        val target = (page.toLong() + direction * 5).coerceIn(1L, pageCount.toLong()).toInt()
                        PageCell(cell, S.PagerGo.text + " " + target, enabled, direction, jump = true) {
                            onPageChange(target)
                        }
                    } else {
                        PageCell(cell, S.PagerPage.text + " " + number, enabled, number = number, current = number == page) {
                            if (number != page) onPageChange(number)
                        }
                    }
                }
                PageCell(cell, S.PagerNext.text, enabled && page < pageCount, direction = 1) { onPageChange(page + 1) }
            }
        }
    }
}

// Null marks a jump. Keep the same number of slots as the window crosses an edge.
private fun pageWindow(page: Int, count: Int, capacity: Int): List<Int?> {
    if (count <= capacity) return (1..count).toList()
    if (capacity <= 3) {
        val first = (page - capacity / 2).coerceIn(1, count - (capacity - 1))
        return List(capacity) { first + it }
    }
    val edge = capacity / 2 + 1
    if (page <= edge) return (1..(capacity - 2)).toList() + listOf(null, count)
    if (page > count - edge) return listOf(1, null) + ((count - capacity + 3)..count).toList()
    val radius = (capacity - 5) / 2
    return listOf(1, null) + (page - radius..page + radius).toList() + listOf(null, count)
}

@Composable
private fun PageCell(
    modifier: Modifier,
    name: String,
    enabled: Boolean,
    direction: Int = 0,
    jump: Boolean = false,
    number: Int? = null,
    current: Boolean = false,
    action: () -> Unit,
) {
    val shape = Aurora.shapes.pill
    val colors = Aurora.colors
    val source = remember { MutableInteractionSource() }
    val hover by source.collectIsHoveredAsState()
    val ink by ControlMotion.tint(when {
        !enabled -> colors.textTertiary
        current -> colors.onPrimaryContainer
        else -> colors.textPrimary
    })
    Box(
        modifier.semantics {
            contentDescription = name
            if (number != null) selected = current
        }.keyboardFocusRing(shape).auroraClickable(shape, source, enabled, onClick = action),
        contentAlignment = Alignment.Center,
    ) {
        if (number != null) {
            AuroraText(number.toString(), style = Aurora.typography.label, color = { ink })
        } else {
            val sign = if (LocalLayoutDirection.current == LayoutDirection.Rtl) -direction else direction
            Canvas(Modifier.size(18.dp)) {
                if (jump && !hover) {
                    for (i in -1..1) drawCircle(ink, 1.3.dp.toPx(), center + Offset(i * 5.dp.toPx(), 0f))
                } else {
                    val dx = sign * 2.dp.toPx()
                    val dy = 4.dp.toPx()
                    repeat(if (jump) 2 else 1) { i ->
                        val pivot = if (jump) center + Offset((i * 2 - 1) * dx * 1.5f, 0f) else center
                        for (side in listOf(-1, 1)) drawLine(ink, pivot + Offset(-dx, side * dy),
                            pivot + Offset(dx, 0f), 1.7.dp.toPx(), StrokeCap.Round)
                    }
                }
            }
        }
    }
}
