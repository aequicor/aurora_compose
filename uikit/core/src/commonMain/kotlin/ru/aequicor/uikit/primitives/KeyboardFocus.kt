package ru.aequicor.uikit.primitives

import ru.aequicor.uikit.tokens.AuroraInternalApi
import androidx.compose.foundation.border
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusDirection
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.input.InputMode
import androidx.compose.ui.input.key.*
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.PointerEventType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalInputModeManager
import ru.aequicor.uikit.theme.Aurora

private val KeyEvent.isTabNavigation: Boolean
    get() = key == Key.Tab && !isCtrlPressed && !isAltPressed && !isMetaPressed

/** The key event belongs to the old target. Its destination must see the same input mode. */
@Stable
@AuroraInternalApi
class FocusNavigation {
    var keyboard by mutableStateOf<Boolean?>(null)

    // A shell can bind the same command as a rich-text editor. Track the
    // focused owner, including handoff between two editors in one frame.
    private var formattingOwner: Any? = null
    val editingRichText get() = formattingOwner != null
    fun textEditorFocus(owner: Any, focused: Boolean) {
        if (focused) formattingOwner = owner
        else if (formattingOwner === owner) formattingOwner = null
    }

    val observer = Modifier
        .pointerInput(this) {
            awaitPointerEventScope {
                while (true) {
                    if (awaitPointerEvent(PointerEventPass.Initial).type == PointerEventType.Press) {
                        keyboard = false
                    }
                }
            }
        }
        .onPreviewKeyEvent { event ->
            if (event.type == KeyEventType.KeyDown && event.isTabNavigation) keyboard = true
            false
        }
}

@AuroraInternalApi
val LocalFocusNavigation = staticCompositionLocalOf<FocusNavigation?> { null }

@Composable
@AuroraInternalApi
fun rememberFocusVisibility(): FocusVisibility {
    val navigation = LocalFocusNavigation.current
    return remember(navigation) { FocusVisibility(navigation) }
}

@Stable
class FocusVisibility internal constructor(shared: FocusNavigation?) {
    private val navigation = shared ?: FocusNavigation()
    var focused by mutableStateOf(false)
        private set

    val visible: Boolean
        @Composable get() = focused && (navigation.keyboard
            ?: (LocalInputModeManager.current.inputMode == InputMode.Keyboard))

    /** Keep actual focus; the next Tab or Shift+Tab makes its indicator visible again. */
    fun hideIndicator() { navigation.keyboard = false }

    val observer = (if (shared == null) navigation.observer else Modifier)
        .onFocusChanged { focused = it.isFocused }
}

/** Intercept before an editor can insert a tab. Preserve Enter, text editing and OS shortcuts. */
@Composable
@AuroraInternalApi
fun Modifier.fieldNavigation(): Modifier {
    val manager = LocalFocusManager.current
    return onPreviewKeyEvent { event ->
        if (!event.isTabNavigation) return@onPreviewKeyEvent false
        if (event.type == KeyEventType.KeyDown) {
            manager.moveFocus(if (event.isShiftPressed) FocusDirection.Previous else FocusDirection.Next)
        }
        true
    }
}

/** Attach before clickable, selectable or focusable. Static borders belong to the surface itself. */
@Composable
fun Modifier.keyboardFocusRing(shape: Shape, color: Color = Aurora.colors.primary): Modifier {
    val focus = rememberFocusVisibility()
    val observed = then(focus.observer)
    return if (focus.visible) observed.border(Aurora.focus.ringWidth, color, shape) else observed
}
