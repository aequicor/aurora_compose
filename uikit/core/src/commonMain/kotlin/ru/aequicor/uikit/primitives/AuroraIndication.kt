package ru.aequicor.uikit.primitives

import androidx.compose.foundation.IndicationNodeFactory
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.FocusInteraction
import androidx.compose.foundation.interaction.InteractionSource
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.selection.selectable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.drawOutline
import androidx.compose.ui.graphics.drawscope.ContentDrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.inset
import androidx.compose.ui.input.InputMode
import androidx.compose.ui.node.CompositionLocalConsumerModifierNode
import androidx.compose.ui.node.DrawModifierNode
import androidx.compose.ui.node.currentValueOf
import androidx.compose.ui.platform.LocalInputModeManager
import androidx.compose.ui.semantics.Role
import kotlinx.coroutines.launch
import ru.aequicor.uikit.theme.LocalAuroraColors
import ru.aequicor.uikit.theme.LocalAuroraFocus
import ru.aequicor.uikit.theme.LocalAuroraShapes

/** Default for Foundation actions. Custom surfaces only supply their geometry and contrast. */
internal data class AuroraIndication(
    val shape: Shape? = null,
    val onPrimary: Boolean = false,
) : IndicationNodeFactory {
    override fun create(interactionSource: InteractionSource): Modifier.Node = Ring(interactionSource)

    private inner class Ring(private val source: InteractionSource) :
        Modifier.Node(), DrawModifierNode, CompositionLocalConsumerModifierNode {
        private var focused by mutableStateOf(false)

        override fun onAttach() {
            coroutineScope.launch {
                source.interactions.collect { event ->
                    when (event) {
                        is FocusInteraction.Focus -> focused = true
                        is FocusInteraction.Unfocus -> focused = false
                    }
                }
            }
        }

        override fun onDetach() { focused = false }

        override fun ContentDrawScope.draw() {
            drawContent()
            if (!focused) return
            val keyboard = currentValueOf(LocalFocusNavigation)?.keyboard
                ?: (currentValueOf(LocalInputModeManager).inputMode == InputMode.Keyboard)
            if (!keyboard) return
            val colors = currentValueOf(LocalAuroraColors)
            val outline = shape ?: currentValueOf(LocalAuroraShapes).small
            val width = currentValueOf(LocalAuroraFocus).ringWidth.toPx().coerceAtMost(size.minDimension / 2)
            if (width <= 0f) return
            inset(width / 2) {
                drawOutline(outline.createOutline(size, layoutDirection, this),
                    if (onPrimary) colors.primaryContainer else colors.primary, style = Stroke(width))
            }
        }
    }
}

/** Use these for controls with a custom shape. Plain clickable/selectable inherit LocalIndication. */
fun Modifier.auroraClickable(
    shape: Shape,
    interactionSource: MutableInteractionSource? = null,
    enabled: Boolean = true,
    role: Role? = Role.Button,
    onPrimary: Boolean = false,
    onClick: () -> Unit,
): Modifier = clickable(interactionSource, AuroraIndication(shape, onPrimary), enabled, role = role, onClick = onClick)

fun Modifier.auroraSelectable(
    selected: Boolean,
    shape: Shape,
    interactionSource: MutableInteractionSource? = null,
    enabled: Boolean = true,
    role: Role = Role.RadioButton,
    onClick: () -> Unit,
): Modifier = selectable(selected, interactionSource, AuroraIndication(shape), enabled, role, onClick)
