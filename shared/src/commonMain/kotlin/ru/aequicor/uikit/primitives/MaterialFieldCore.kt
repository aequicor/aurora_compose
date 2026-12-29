package ru.aequicor.uikit.primitives

import androidx.compose.foundation.interaction.FocusInteraction
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.*
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.TextFieldDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.VisualTransformation
import ru.aequicor.uikit.motion.inspectedLabel
import ru.aequicor.uikit.primitives.GalleryText as Text
import ru.aequicor.uikit.theme.Aurora
import ru.aequicor.uikit.tokens.FieldBorder
import ru.aequicor.uikit.tokens.FieldFocus

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun MaterialFieldCore(
    value: String,
    onValueChange: (String) -> Unit,
    label: String,
    modifier: Modifier,
    placeholder: String,
    errorText: String?,
    enabled: Boolean,
    singleLine: Boolean,
    border: FieldBorder,
    focusIndicator: FieldFocus,
) {
    val colors = Aurora.colors
    Column(modifier) {
        AuroraTextInput(
            value, onValueChange, modifier = Modifier.defaultMinSize(minHeight = TextFieldDefaults.MinHeight),
            errorText = errorText, enabled = enabled, singleLine = singleLine, minLines = if (singleLine) 1 else 3,
            border = border, focusIndicator = focusIndicator, filled = true,
        ) { focus, editor ->
            // Keep real editor focus independent from Material's floating label. A pointer
            // may lift an empty label to reveal the hint. Tab alone leaves it in place.
            val decoration = remember { MutableInteractionSource() }
            if (focus.focused && !focus.visible) {
                DisposableEffect(decoration) {
                    val enter = FocusInteraction.Focus()
                    decoration.tryEmit(enter)
                    onDispose { decoration.tryEmit(FocusInteraction.Unfocus(enter)) }
                }
            }
            TextFieldDefaults.DecorationBox(
                value = value,
                innerTextField = {
                    // Material reserves a row under the label. While the empty label
                    // stays expanded, place the caret beside it on the same line.
                    val position = if (value.isEmpty() && focus.visible) {
                        Modifier.offset(x = -Aurora.spacing.tiny, y = -Aurora.spacing.large)
                    } else Modifier
                    Box(position) { editor() }
                },
                enabled = enabled,
                singleLine = singleLine,
                visualTransformation = VisualTransformation.None,
                interactionSource = decoration,
                label = { Text(label, Modifier.inspectedLabel(value.isNotEmpty() || (focus.focused && !focus.visible))) },
                placeholder = { Text(placeholder) },
                isError = errorText != null,
                colors = TextFieldDefaults.colors(
                    focusedLabelColor = colors.textSecondary, unfocusedLabelColor = colors.textSecondary,
                    disabledLabelColor = colors.textTertiary, errorLabelColor = colors.danger,
                    focusedPlaceholderColor = colors.textTertiary, unfocusedPlaceholderColor = colors.textTertiary,
                ),
                // fieldSurface owns the fill and the single, fixed-width indicator.
                container = {},
            )
        }
        FieldError(errorText)
    }
}
