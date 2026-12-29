package ru.aequicor.uikit.components.dropdown

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.unit.IntSize
import kotlin.math.max
import kotlin.math.min

internal enum class MenuPlacementSide {
    Top,
    Bottom,
    Left,
    Right,
}

internal data class MenuPlacement(
    val left: Float,
    val top: Float,
    val width: Int,
    val height: Int,
    val side: MenuPlacementSide,
    val originXFraction: Float,
    val originYFraction: Float,
    val maxHeight: Int,
) {
    fun toRect(): Rect = Rect(left, top, left + width, top + height)
}

internal data class MenuPlacementMetrics(
    val viewportPadding: Float,
    val sideOffset: Float,
    val submenuAlignOffset: Float,
    val submenuStackIndent: Float,
    val submenuStackGap: Float,
)

internal fun clampPlacement(value: Float, minValue: Float, maxValue: Float): Float =
    min(max(value, minValue), max(minValue, maxValue))

internal fun placeVerticalMenu(
    trigger: Rect,
    contentSize: IntSize,
    side: MenuPlacementSide,
    align: AuroraDropdownMenuAlign,
    offset: Float,
    windowSize: IntSize,
    metrics: MenuPlacementMetrics,
): MenuPlacement {
    val viewWidth = windowSize.width.toFloat()
    val viewHeight = windowSize.height.toFloat()
    val padding = metrics.viewportPadding
    val below = trigger.top + trigger.height + offset
    val roomBelow = viewHeight - padding - below
    val roomAbove = trigger.top - offset - padding
    val used = when (side) {
        MenuPlacementSide.Top ->
            if (contentSize.height <= roomAbove || roomAbove >= roomBelow) {
                MenuPlacementSide.Top
            } else {
                MenuPlacementSide.Bottom
            }

        else ->
            if (contentSize.height <= roomBelow || roomBelow >= roomAbove) {
                MenuPlacementSide.Bottom
            } else {
                MenuPlacementSide.Top
            }
    }
    val maxHeight = max(if (used == MenuPlacementSide.Bottom) roomBelow else roomAbove, 0f)
    val height = min(contentSize.height.toFloat(), maxHeight)
    val start = when (align) {
        AuroraDropdownMenuAlign.Start -> trigger.left
        AuroraDropdownMenuAlign.End -> trigger.left + trigger.width - contentSize.width
        AuroraDropdownMenuAlign.Center -> trigger.left + trigger.width / 2f - contentSize.width / 2f
    }
    val x = clampPlacement(start, padding, viewWidth - contentSize.width - padding)
    val y = if (used == MenuPlacementSide.Bottom) {
        below
    } else {
        trigger.top - offset - height
    }
    val anchorX = when (align) {
        AuroraDropdownMenuAlign.Start -> trigger.left
        AuroraDropdownMenuAlign.End -> trigger.left + trigger.width
        AuroraDropdownMenuAlign.Center -> trigger.left + trigger.width / 2f
    }
    val originX = clampPlacement(anchorX - x, 0f, contentSize.width.toFloat())
    val originY = if (used == MenuPlacementSide.Bottom) 0f else height
    return MenuPlacement(
        left = x,
        top = y,
        width = contentSize.width,
        height = height.toInt(),
        side = used,
        originXFraction = if (contentSize.width > 0) originX / contentSize.width else 0f,
        originYFraction = if (height > 0f) originY / height else 0f,
        maxHeight = maxHeight.toInt(),
    )
}

internal fun placeHorizontalMenu(
    anchor: Rect,
    contentSize: IntSize,
    offset: Float,
    windowSize: IntSize,
    metrics: MenuPlacementMetrics,
): MenuPlacement {
    val viewWidth = windowSize.width.toFloat()
    val viewHeight = windowSize.height.toFloat()
    val padding = metrics.viewportPadding
    val right = anchor.left + anchor.width + offset
    val left = anchor.left - contentSize.width - offset
    val fitsRight = right + contentSize.width <= viewWidth - padding
    val fitsLeft = left >= padding
    if (!fitsRight && !fitsLeft) {
        val stackedTrigger = Rect(
            left = anchor.left + metrics.submenuStackIndent,
            top = anchor.top,
            right = anchor.right,
            bottom = anchor.bottom,
        )
        return placeVerticalMenu(
            trigger = stackedTrigger,
            contentSize = contentSize,
            side = MenuPlacementSide.Bottom,
            align = AuroraDropdownMenuAlign.Start,
            offset = metrics.submenuStackGap,
            windowSize = windowSize,
            metrics = metrics,
        )
    }
    val used = MenuPlacementSide.Right.takeIf { fitsRight } ?: MenuPlacementSide.Left
    val maxHeight = max(viewHeight - padding * 2f, 0f)
    val height = min(contentSize.height.toFloat(), maxHeight)
    val x = if (used == MenuPlacementSide.Right) right else left
    val y = clampPlacement(
        anchor.top - metrics.submenuAlignOffset,
        padding,
        viewHeight - height - padding,
    )
    val originY = clampPlacement(anchor.top + anchor.height / 2f - y, 0f, height)
    val originX = if (used == MenuPlacementSide.Right) 0f else contentSize.width.toFloat()
    return MenuPlacement(
        left = x,
        top = y,
        width = contentSize.width,
        height = height.toInt(),
        side = used,
        originXFraction = if (contentSize.width > 0) originX / contentSize.width else 0f,
        originYFraction = if (height > 0f) originY / height else 0f,
        maxHeight = maxHeight.toInt(),
    )
}

/** Ray casting point-in-polygon test used by the submenu hover corridor. */
internal fun pointInPolygon(point: Offset, polygon: List<Offset>): Boolean {
    if (polygon.size < 3) return false
    var inside = false
    var j = polygon.lastIndex
    for (i in polygon.indices) {
        val a = polygon[i]
        val b = polygon[j]
        if ((a.y > point.y) != (b.y > point.y) &&
            point.x < (b.x - a.x) * (point.y - a.y) / (b.y - a.y) + a.x
        ) {
            inside = !inside
        }
        j = i
    }
    return inside
}
