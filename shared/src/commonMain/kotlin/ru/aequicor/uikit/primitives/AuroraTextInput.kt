package ru.aequicor.uikit.primitives

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.semantics.*
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.text.input.VisualTransformation
import ru.aequicor.uikit.motion.smoothContentSize
import ru.aequicor.uikit.theme.Aurora
import ru.aequicor.uikit.tokens.AuroraDepth
import ru.aequicor.uikit.tokens.FieldBorder
import ru.aequicor.uikit.tokens.FieldFocus

/** Input focus never changes the border, label or fill during keyboard navigation. */
@Composable
internal fun Modifier.fieldSurface(
    border: FieldBorder,
    focus: FocusVisibility,
    focusIndicator: FieldFocus,
    enabled: Boolean,
    invalid: Boolean,
    filled: Boolean,
    shape: Shape,
    fieldStyle: Boolean,
): Modifier {
    val colors = Aurora.colors
    val fill = when {
        enabled && focusIndicator == FieldFocus.ClickFill && focus.focused && !focus.visible -> colors.navigationSelected
        filled -> if (fieldStyle) colors.fieldFill else colors.surfaceInset
        else -> Color.Transparent
    }
    val stroke = when {
        invalid -> colors.danger
        !enabled -> colors.border
        else -> if (fieldStyle) colors.fieldBorder else colors.borderStrong
    }
    val width = AuroraDepth.hairline
    val surface = background(fill, shape)
    return when (border) {
        FieldBorder.None -> surface
        FieldBorder.Outline -> surface.border(width, stroke, shape)
        FieldBorder.Underline -> surface.drawWithContent {
            drawContent()
            val thickness = width.toPx()
            val y = size.height - thickness / 2
            drawLine(stroke, Offset(0f, y), Offset(size.width, y), thickness)
        }
    }
}

/** Shared editor for fields, search and custom decorations. The theme supplies interaction policy. */
@Composable
internal fun AuroraTextInput(
    value: String,
    onValueChange: (String) -> Unit,
    modifier: Modifier = Modifier,
    label: String? = null,
    errorText: String? = null,
    enabled: Boolean = true,
    singleLine: Boolean = true,
    minLines: Int = 1,
    textStyle: TextStyle = Aurora.typography.body,
    border: FieldBorder = Aurora.focus.plainBorder,
    focusIndicator: FieldFocus = Aurora.focus.fieldFocus,
    filled: Boolean = false,
    shape: Shape = if (filled && border != FieldBorder.Outline) Aurora.shapes.extraSmall else Aurora.shapes.medium,
    fieldStyle: Boolean = false,
    transformation: VisualTransformation = VisualTransformation.None,
    keyboardOptions: KeyboardOptions = KeyboardOptions.Default,
    keyboardActions: KeyboardActions = KeyboardActions.Default,
    decoration: @Composable (FocusVisibility, @Composable () -> Unit) -> Unit = { _, editor -> editor() },
) {
    val editor = rememberFieldValue(value)
    AuroraTextInput(
        editor.value, {
            val changed = editor.value.text != it.text
            editor.value = it
            if (changed) onValueChange(it.text)
        }, modifier, label, errorText, enabled, singleLine, minLines, textStyle, border,
        focusIndicator, filled, shape, fieldStyle, transformation, keyboardOptions, keyboardActions, decoration,
    )
}

/** Preserve selection and IME composition while the caller controls the text. */
@Composable
internal fun rememberFieldValue(value: String): MutableState<TextFieldValue> {
    val editor = remember { mutableStateOf(TextFieldValue(value)) }
    if (editor.value.text != value) editor.value = editor.value.copy(text = value)
    return editor
}

@Composable
internal fun AuroraTextInput(
    value: TextFieldValue,
    onValueChange: (TextFieldValue) -> Unit,
    modifier: Modifier = Modifier,
    label: String? = null,
    errorText: String? = null,
    enabled: Boolean = true,
    singleLine: Boolean = true,
    minLines: Int = 1,
    textStyle: TextStyle = Aurora.typography.body,
    border: FieldBorder = Aurora.focus.plainBorder,
    focusIndicator: FieldFocus = Aurora.focus.fieldFocus,
    filled: Boolean = false,
    shape: Shape = if (filled && border != FieldBorder.Outline) Aurora.shapes.extraSmall else Aurora.shapes.medium,
    fieldStyle: Boolean = false,
    transformation: VisualTransformation = VisualTransformation.None,
    keyboardOptions: KeyboardOptions = KeyboardOptions.Default,
    keyboardActions: KeyboardActions = KeyboardActions.Default,
    decoration: @Composable (FocusVisibility, @Composable () -> Unit) -> Unit = { _, editor -> editor() },
) {
    val colors = Aurora.colors
    val focus = rememberFocusVisibility()
    val style = textStyle.copy(color = when {
        !enabled -> colors.textTertiary
        fieldStyle -> colors.fieldText
        else -> colors.textPrimary
    })
    val layer = LocalBrowserText.current
    val layout = if (layer != null) remember { mutableStateOf<TextLayoutResult?>(null) } else null
    // During IME composition the editor also paints the active composition range.
    val (observer, covered) = layer?.textCoverage() ?: (Modifier to true)
    val html = !covered && value.composition == null
    val maxLines = if (singleLine) 1 else 6
    BasicTextField(
        value = value,
        onValueChange = onValueChange,
        modifier = modifier.fillMaxWidth().then(observer).then(focus.observer).fieldNavigation()
            .fieldSurface(border, focus, focusIndicator, enabled, errorText != null, filled, shape, fieldStyle)
            .then(if (singleLine) Modifier else Modifier.smoothContentSize())
            .semantics {
                if (label != null) contentDescription = label
                if (errorText != null) error(errorText)
            },
        enabled = enabled,
        singleLine = singleLine,
        minLines = minLines,
        // The browser decoration scrolls the editor and its HTML glyphs together.
        maxLines = if (layer != null && !singleLine) Int.MAX_VALUE else maxLines,
        visualTransformation = transformation,
        keyboardOptions = keyboardOptions,
        keyboardActions = keyboardActions,
        textStyle = if (html) style.copy(color = Color.Transparent) else style,
        onTextLayout = { layout?.value = it },
        cursorBrush = SolidColor(colors.textPrimary),
        decorationBox = { editor ->
            if (layer == null || layout == null) {
                decoration(focus, editor)
            } else {
                decoration(focus) {
                    layer.Editor(
                        layout, style, singleLine, maxLines, value.selection.end,
                        atTrailingBreak = !singleLine && focus.focused && value.selection.collapsed &&
                            value.selection.end == value.text.length && value.text.endsWith('\n'),
                        showText = html,
                        editor = editor,
                    )
                }
            }
        },
    )
}
