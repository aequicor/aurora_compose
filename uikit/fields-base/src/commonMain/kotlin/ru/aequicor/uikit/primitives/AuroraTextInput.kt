package ru.aequicor.uikit.primitives

import ru.aequicor.uikit.tokens.AuroraInternalApi
import androidx.compose.foundation.ScrollState
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.input.InputTransformation
import androidx.compose.foundation.text.input.OutputTransformation
import androidx.compose.foundation.text.input.TextFieldDecorator
import androidx.compose.foundation.text.input.TextFieldState
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.isSpecified
import androidx.compose.ui.unit.Density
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
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.text.input.VisualTransformation
import ru.aequicor.uikit.motion.smoothContentSize
import ru.aequicor.uikit.theme.Aurora
import ru.aequicor.uikit.tokens.AuroraDepth
import ru.aequicor.uikit.tokens.FieldBorder
import ru.aequicor.uikit.tokens.FieldFocus

/** Input focus never changes the border, label or fill during keyboard navigation. */
@Composable
@AuroraInternalApi
fun Modifier.fieldSurface(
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
fun AuroraTextInput(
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
        focusIndicator, filled, shape, fieldStyle, transformation, keyboardOptions, keyboardActions, decoration = decoration,
    )
}

/** Preserve selection and IME composition while the caller controls the text. */
@Composable
@AuroraInternalApi
fun rememberFieldValue(value: String): MutableState<TextFieldValue> {
    val editor = remember { mutableStateOf(TextFieldValue(value)) }
    if (editor.value.text != value) editor.value = editor.value.copy(text = value)
    return editor
}

@Composable
fun AuroraTextInput(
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
    maxLines: Int = if (singleLine) 1 else 6,
    onTextLayout: (TextLayoutResult) -> Unit = {},
    showCursor: Boolean = true,
    readOnly: Boolean = false,
    fillWidth: Boolean = true,
    interactionSource: MutableInteractionSource? = null,
    cursorBrush: Brush? = null,
    decoration: @Composable (FocusVisibility, @Composable () -> Unit) -> Unit = { _, editor -> editor() },
) {
    val colors = Aurora.colors
    val focus = rememberFocusVisibility()
    if (!singleLine && focus.focused && value.selection.max == value.text.length && value.text.endsWith('\n')) {
        PreserveTrailingBreak(value.selection.min)
    }
    BasicTextField(
        value = value,
        onValueChange = onValueChange,
        modifier = (if (fillWidth) modifier.fillMaxWidth() else modifier).then(focus.observer).fieldNavigation()
            .fieldSurface(border, focus, focusIndicator, enabled, errorText != null, filled, shape, fieldStyle)
            .then(if (singleLine || maxLines == Int.MAX_VALUE) Modifier else Modifier.smoothContentSize())
            .semantics {
                if (label != null) contentDescription = label
                if (errorText != null) error(errorText)
            },
        enabled = enabled,
        readOnly = readOnly,
        interactionSource = interactionSource,
        singleLine = singleLine,
        minLines = minLines,
        maxLines = maxLines,
        onTextLayout = onTextLayout,
        visualTransformation = transformation,
        keyboardOptions = keyboardOptions,
        keyboardActions = keyboardActions,
        textStyle = textStyle.copy(color = when {
            !enabled -> colors.textTertiary
            !fillWidth && textStyle.color.isSpecified -> textStyle.color
            fieldStyle -> colors.fieldText
            else -> colors.textPrimary
        }),
        cursorBrush = cursorBrush ?: SolidColor(if (showCursor) colors.textPrimary else Color.Unspecified),
        decorationBox = { editor -> decoration(focus, editor) },
    )
}

@Composable
internal expect fun PreserveTrailingBreak(selectionStart: Int)

/**
 * Bare editor for a composite control that owns the surrounding label and surface.
 * Its parent controls width, decoration and errors. Focus and Tab handling still
 * belong to Aurora, including when the app supplies an interaction source.
 */
@Composable
fun AuroraEditor(
    value: String,
    onValueChange: (String) -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    readOnly: Boolean = false,
    textStyle: TextStyle = Aurora.typography.fieldText,
    keyboardOptions: KeyboardOptions = KeyboardOptions.Default,
    keyboardActions: KeyboardActions = KeyboardActions.Default,
    singleLine: Boolean = false,
    maxLines: Int = if (singleLine) 1 else Int.MAX_VALUE,
    minLines: Int = 1,
    visualTransformation: VisualTransformation = VisualTransformation.None,
    onTextLayout: (TextLayoutResult) -> Unit = {},
    interactionSource: MutableInteractionSource? = null,
    cursorBrush: Brush = SolidColor(Aurora.colors.fieldAccent),
    decorationBox: @Composable (@Composable () -> Unit) -> Unit = { it() },
) {
    val edit = rememberFieldValue(value)
    AuroraEditor(edit.value, { next ->
        val changed = edit.value.text != next.text
        edit.value = next
        if (changed) onValueChange(next.text)
    }, modifier, enabled, readOnly, textStyle, keyboardOptions, keyboardActions, singleLine,
        maxLines, minLines, visualTransformation, onTextLayout, interactionSource, cursorBrush, decorationBox)
}

@Composable
fun AuroraEditor(
    value: TextFieldValue,
    onValueChange: (TextFieldValue) -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    readOnly: Boolean = false,
    textStyle: TextStyle = Aurora.typography.fieldText,
    keyboardOptions: KeyboardOptions = KeyboardOptions.Default,
    keyboardActions: KeyboardActions = KeyboardActions.Default,
    singleLine: Boolean = false,
    maxLines: Int = if (singleLine) 1 else Int.MAX_VALUE,
    minLines: Int = 1,
    visualTransformation: VisualTransformation = VisualTransformation.None,
    onTextLayout: (TextLayoutResult) -> Unit = {},
    interactionSource: MutableInteractionSource? = null,
    cursorBrush: Brush = SolidColor(Aurora.colors.fieldAccent),
    decorationBox: @Composable (@Composable () -> Unit) -> Unit = { it() },
) {
    AuroraTextInput(
        value = value, onValueChange = onValueChange, modifier = modifier,
        enabled = enabled, readOnly = readOnly, textStyle = textStyle, singleLine = singleLine,
        maxLines = maxLines, minLines = minLines, keyboardOptions = keyboardOptions,
        keyboardActions = keyboardActions, transformation = visualTransformation, onTextLayout = onTextLayout,
        border = FieldBorder.None, focusIndicator = FieldFocus.CaretOnly, fillWidth = false,
        cursorBrush = cursorBrush, interactionSource = interactionSource,
        decoration = { _, field -> decorationBox(field) },
    )
}

/** State-based editing preserves IME composition, scroll, input and output transformations. */
@Composable
fun AuroraTextInput(
    state: TextFieldState,
    modifier: Modifier = Modifier,
    readOnly: Boolean = false,
    enabled: Boolean = true,
    textStyle: TextStyle = Aurora.typography.fieldText,
    cursorBrush: Brush = SolidColor(Aurora.colors.fieldAccent),
    inputTransformation: InputTransformation? = null,
    outputTransformation: OutputTransformation? = null,
    decorator: TextFieldDecorator? = null,
    scrollState: ScrollState = rememberScrollState(),
    onTextLayout: (Density.(() -> TextLayoutResult?) -> Unit)? = null,
) {
    val style = if (textStyle.color.isSpecified) textStyle else textStyle.copy(color = Aurora.colors.fieldText)
    BasicTextField(
        state = state, modifier = modifier.fieldNavigation(),
        enabled = enabled, readOnly = readOnly, textStyle = style,
        cursorBrush = cursorBrush, inputTransformation = inputTransformation,
        outputTransformation = outputTransformation, decorator = decorator,
        scrollState = scrollState, onTextLayout = onTextLayout,
    )
}
