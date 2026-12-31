package ru.aequicor.uikit.chat

import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.input.pointer.*
import androidx.compose.ui.layout.LayoutCoordinates
import androidx.compose.ui.layout.boundsInWindow
import androidx.compose.ui.layout.onGloballyPositioned

/** A desktop badge is admitted by the message text/surface, never by the blank
 * strip reserved for a hidden work header or by an invisible button. */
@Stable
internal class MessageHoverArea(private val menu: ChatMenuState) {
    private var row: LayoutCoordinates? = null
    private var bubble: LayoutCoordinates? = null
    private var button: LayoutCoordinates? = null
    private var onButton = false
    var overBubble by mutableStateOf(false)
        private set
    var connected by mutableStateOf(false)
        private set
    var interactive = false

    val body = Modifier.onGloballyPositioned { bubble = it }
    val trigger = Modifier.onGloballyPositioned { button = it }

    val observer = Modifier.onGloballyPositioned { row = it }.pointerInput(this) {
        awaitPointerEventScope {
            while (true) {
                val event = awaitPointerEvent(PointerEventPass.Initial)
                val mouse = event.changes.firstOrNull { it.type == PointerType.Mouse } ?: continue
                val point = row?.takeIf { it.isAttached }?.localToWindow(mouse.position) ?: continue
                when (event.type) {
                    PointerEventType.Enter, PointerEventType.Move ->
                        update(point, allowOpen = !mouse.pressed)
                    PointerEventType.Scroll -> update(point, allowOpen = false)
                    PointerEventType.Exit -> {
                        connected = false
                        overBubble = false
                        // The popup itself can cause an exit with no physical movement.
                        if (button?.takeIf { it.isAttached }?.boundsInWindow()?.contains(point) != true) onButton = false
                    }
                }
            }
        }
    }

    private fun update(point: Offset, allowOpen: Boolean) {
        val rect = bubble?.takeIf { it.isAttached }?.boundsInWindow() ?: return
        val action = button?.takeIf { it.isAttached }?.boundsInWindow()
        overBubble = rect.contains(point)
        connected = overBubble || action != null && Rect(
            minOf(action.left, rect.left), action.top, maxOf(rect.right, action.right), action.bottom,
        ).contains(point)
        val hit = action?.contains(point) == true
        if (hit && !onButton && interactive && allowOpen && !menu.open) menu.show(byHover = true)
        onButton = hit
    }
}
