package ru.aequicor.uikit.primitives

import ru.aequicor.uikit.tokens.AuroraInternalApi
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import ru.aequicor.uikit.effects.hoverAction
import ru.aequicor.uikit.theme.Aurora
import ru.aequicor.uikit.tokens.FieldBorder
import ru.aequicor.uikit.tokens.FieldFocus

@Composable
@AuroraInternalApi
fun FieldCaption(label: String, enabled: Boolean, invalid: Boolean) {
    val colors = Aurora.colors
    Text(label, Modifier.padding(bottom = Aurora.spacing.extraSmall + Aurora.spacing.tiny),
        style = Aurora.typography.fieldLabel, color = when {
            !enabled -> colors.textTertiary
            invalid -> colors.danger
            else -> colors.fieldText
        })
}

@Composable
@AuroraInternalApi
fun FieldAction(icon: ImageVector, description: String, enabled: Boolean, onClick: () -> Unit) {
    val shape = Aurora.shapes.pill
    val action = if (enabled) Modifier.hoverAction(shape, onClick = onClick)
        else Modifier.auroraClickable(shape, enabled = false, onClick = onClick)
    Box(Modifier.size(44.dp).then(action), contentAlignment = Alignment.Center) {
        Icon(icon, description, Modifier.size(20.dp), tint = if (enabled) Aurora.colors.fieldLabel else Aurora.colors.textTertiary)
    }
}

@Composable
@AuroraInternalApi
fun FieldInput(
    value: String,
    onValueChange: (String) -> Unit,
    label: String,
    modifier: Modifier,
    placeholder: String,
    errorText: String?,
    enabled: Boolean,
    border: FieldBorder,
    focusIndicator: FieldFocus = Aurora.focus.fieldFocus,
    showLabel: Boolean = true,
    filled: Boolean = false,
    shape: Shape = Aurora.shapes.medium,
    editorModifier: Modifier = Modifier,
    transformation: VisualTransformation = VisualTransformation.None,
    keyboardOptions: KeyboardOptions = KeyboardOptions.Default,
    keyboardActions: KeyboardActions = KeyboardActions.Default,
    leading: (@Composable () -> Unit)? = null,
    trailing: (@Composable () -> Unit)? = null,
    overlay: (@Composable BoxScope.() -> Unit)? = null,
) {
    val editor = rememberFieldValue(value)
    FieldInput(
        editor.value, {
            val changed = editor.value.text != it.text
            editor.value = it
            if (changed) onValueChange(it.text)
        }, label, modifier, placeholder, errorText, enabled, border, focusIndicator,
        showLabel, filled, shape, editorModifier, transformation, keyboardOptions, keyboardActions,
        leading, trailing, overlay,
    )
}

@Composable
@AuroraInternalApi
fun FieldInput(
    value: TextFieldValue,
    onValueChange: (TextFieldValue) -> Unit,
    label: String,
    modifier: Modifier,
    placeholder: String,
    errorText: String?,
    enabled: Boolean,
    border: FieldBorder,
    focusIndicator: FieldFocus = Aurora.focus.fieldFocus,
    showLabel: Boolean = true,
    filled: Boolean = false,
    shape: Shape = Aurora.shapes.medium,
    editorModifier: Modifier = Modifier,
    transformation: VisualTransformation = VisualTransformation.None,
    keyboardOptions: KeyboardOptions = KeyboardOptions.Default,
    keyboardActions: KeyboardActions = KeyboardActions.Default,
    leading: (@Composable () -> Unit)? = null,
    trailing: (@Composable () -> Unit)? = null,
    overlay: (@Composable BoxScope.() -> Unit)? = null,
) {
    val space = Aurora.spacing
    val inset = if (border == FieldBorder.Underline) 0.dp else space.medium + space.tiny + 1.dp
    val style = Aurora.typography.fieldText
    Column(modifier) {
        if (showLabel) FieldCaption(label, enabled, errorText != null)
        Box {
            AuroraTextInput(
                value, onValueChange, editorModifier, label, errorText, enabled,
                border = border, focusIndicator = focusIndicator, filled = filled, shape = shape,
                textStyle = style, fieldStyle = true, transformation = transformation,
                keyboardOptions = keyboardOptions, keyboardActions = keyboardActions,
            ) { _, editor ->
                Row(Modifier.fillMaxWidth().heightIn(min = 48.dp)
                    .padding(start = if (leading == null) inset else 0.dp, end = if (trailing == null) inset else space.tiny),
                    verticalAlignment = Alignment.CenterVertically) {
                    leading?.invoke()
                    Box(Modifier.weight(1f).testTag("field-content"), contentAlignment = Alignment.CenterStart) {
                        if (value.text.isEmpty()) Text(placeholder, style = style, color = Aurora.colors.fieldHint,
                            maxLines = 1, overflow = TextOverflow.Ellipsis)
                        editor()
                    }
                    trailing?.invoke()
                }
            }
            overlay?.invoke(this)
        }
        FieldError(errorText)
    }
}
