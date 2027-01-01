package ru.aequicor.uikit.chat

import androidx.compose.foundation.LocalIndication
import androidx.compose.foundation.focusable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.hoverable
import androidx.compose.foundation.indication
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.PressInteraction
import androidx.compose.foundation.text.selection.SelectionState
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.input.key.*
import androidx.compose.ui.input.pointer.*
import androidx.compose.ui.semantics.*
import androidx.compose.ui.unit.dp
import ru.aequicor.getPlatform
import ru.aequicor.uikit.primitives.auroraClickable

/**
 * For selectable content, SelectionContainer needs the original, unconsumed mouse down. Observe
 * the gesture before selection, claiming only the up of a stationary primary click.
 * Right clicks and Ctrl/Cmd object selection have already been handled by the row.
 */
@Composable
internal fun Modifier.selectableDisclosure(
    shape: Shape, controls: MutableInteractionSource, selection: SelectionState? = null, toggle: () -> Unit,
): Modifier {
    if (getPlatform().usesTouchLayout) return auroraClickable(shape, controls, onClick = toggle)
    val activate by rememberUpdatedState(toggle)
    return hoverable(controls)
        .indication(controls, LocalIndication.current)
        .semantics(mergeDescendants = true) {
            role = Role.Button
            onClick { activate(); true }
        }.onKeyEvent {
            if (it.key != Key.Enter && it.key != Key.NumPadEnter && it.key != Key.Spacebar) false
            else {
                if (it.type == KeyEventType.KeyUp) activate()
                true
            }
        }.focusable(interactionSource = controls)
        .pointerInput(controls, selection) {
            awaitEachGesture {
                val event = awaitPointerEvent(PointerEventPass.Initial)
                val down = event.changes.firstOrNull { it.changedToDown() } ?: return@awaitEachGesture
                if (down.type == PointerType.Mouse && !event.buttons.isPrimaryPressed) return@awaitEachGesture
                val tolerance = if (down.type == PointerType.Mouse) 2.dp.toPx() else viewConfiguration.touchSlop
                val press = PressInteraction.Press(down.position)
                controls.tryEmit(press)
                var clicked = false
                var travel = Offset.Zero
                try {
                    while (true) {
                        val input = awaitPointerEvent(PointerEventPass.Initial)
                        val mouse = input.changes.singleOrNull { it.id == down.id } ?: break
                        // The list can be repositioned between events during disclosure.
                        // Both positions of one change use the same local coordinate system.
                        val delta = mouse.position - mouse.previousPosition
                        travel += delta
                        if (mouse.isConsumed || travel.getDistance() > tolerance) break
                        if (mouse.pressed && delta == Offset.Zero) continue
                        if (mouse.isOutOfBounds(size, extendedTouchPadding)) break
                        if (!mouse.pressed) {
                            mouse.consume()
                            clicked = true
                            // SelectionContainer can select a word on the second
                            // down before it knows this is another stationary tap.
                            // Only the gesture that actually toggles may clear it.
                            if (mouse.type == PointerType.Mouse) selection?.clear()
                            activate()
                            break
                        }
                    }
                } finally {
                    controls.tryEmit(if (clicked) PressInteraction.Release(press) else PressInteraction.Cancel(press))
                }
            }
        }
}
