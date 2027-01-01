package ru.aequicor.uikit.components.ai_chat

import androidx.compose.foundation.ScrollState
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.Orientation
import androidx.compose.foundation.gestures.draggable
import androidx.compose.foundation.gestures.rememberDraggableState
import androidx.compose.foundation.layout.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.layout
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import kotlin.math.roundToInt
import ru.aequicor.uikit.theme.Aurora

@Composable
internal fun BoxScope.PromptScrollbar(scroll: ScrollState, gutter: Dp) {
    val visible by remember(scroll) { derivedStateOf { scroll.viewportSize > 0 && scroll.maxValue > 0 } }
    if (!visible) return
    val minimum = with(LocalDensity.current) { 22.dp.roundToPx() }
    fun thumbHeight(): Int {
        val h = scroll.viewportSize
        return (h * (h.toFloat() / (h + scroll.maxValue))).roundToInt().coerceAtLeast(minimum).coerceAtMost(h)
    }
    val drag = rememberDraggableState { delta ->
        val travel = scroll.viewportSize - thumbHeight()
        if (travel > 0) scroll.dispatchRawDelta(delta * scroll.maxValue / travel)
    }
    Box(Modifier.matchParentSize(), contentAlignment = Alignment.CenterEnd) {
        Box(Modifier.width(gutter).fillMaxHeight().draggable(drag, Orientation.Vertical)) {
            Box(Modifier.align(Alignment.TopCenter).width(4.dp).layout { measurable, constraints ->
                val height = thumbHeight().coerceAtMost(constraints.maxHeight)
                val thumb = measurable.measure(constraints.copy(minHeight = height, maxHeight = height))
                layout(thumb.width, constraints.maxHeight) {
                    val fraction = scroll.value.toFloat() / scroll.maxValue.coerceAtLeast(1)
                    thumb.place(0, ((constraints.maxHeight - height) * fraction).roundToInt())
                }
            }.testTag("prompt-scrollbar").background(Aurora.colors.textSecondary.copy(alpha = .48f), Aurora.shapes.pill))
        }
    }
}
