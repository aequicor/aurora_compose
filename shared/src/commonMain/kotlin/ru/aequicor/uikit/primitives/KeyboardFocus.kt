package ru.aequicor.uikit.primitives

import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.input.InputMode
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalInputModeManager
import ru.aequicor.uikit.theme.Aurora
import ru.aequicor.uikit.tokens.AuroraDepth

/**
 * Actual focus and its visual indicator are independent. Desktop can stay in
 * Keyboard mode during a mouse press, including a click on an already focused item.
 */
@Stable
internal class FocusVisibility {
    var focused by mutableStateOf(false)
        private set
    // A popup can restore focus from a different input context. Prefer the
    // originating event when known, otherwise use the platform's input mode.
    private var fromPointer by mutableStateOf<Boolean?>(null)

    val visible: Boolean
        @Composable get() = focused && when (fromPointer) {
            true -> false
            false -> true
            null -> LocalInputModeManager.current.inputMode == InputMode.Keyboard
        }

    fun restoringFocus(pointer: Boolean) { fromPointer = pointer }

    // Observe before the target, without consuming input or clearing focus.
    val observer = Modifier
        .pointerInput(this) {
            awaitEachGesture {
                awaitFirstDown(requireUnconsumed = false, pass = PointerEventPass.Initial)
                fromPointer = true
                do {
                    val event = awaitPointerEvent(PointerEventPass.Final)
                } while (event.changes.any { it.pressed })
                if (!focused) fromPointer = null
            }
        }
        .onFocusChanged {
            focused = it.isFocused
            if (!focused) fromPointer = null
        }
        .onPreviewKeyEvent {
            if (it.type == KeyEventType.KeyDown && it.key == Key.Tab) fromPointer = false
            false
        }
}

/** Attach before clickable, selectable or focusable. Static borders belong to the surface itself. */
@Composable
fun Modifier.keyboardFocusRing(shape: Shape, color: Color = Aurora.colors.primary): Modifier {
    val focus = remember { FocusVisibility() }
    val observed = then(focus.observer)
    return if (focus.visible) observed.border(AuroraDepth.focusRing, color, shape) else observed
}
