package ru.aequicor.uikit.primitives

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.semantics.*
import androidx.compose.ui.unit.dp
import ru.aequicor.uikit.theme.Aurora

/** The parent owns text and validation. Decoration belongs to the individual field. */
@Composable
internal fun FieldCore(
    value: String,
    change: (String) -> Unit,
    label: String,
    modifier: Modifier,
    placeholder: String,
    errorText: String?,
    enabled: Boolean,
    singleLine: Boolean,
    decoration: @Composable (keyboardFocus: Boolean, input: @Composable () -> Unit) -> Unit,
) {
    val colors = Aurora.colors
    val focus = remember { FocusVisibility() }
    val ink = when {
        !enabled -> colors.textTertiary
        errorText != null -> colors.danger
        focus.focused -> colors.primary
        else -> colors.textSecondary
    }
    Column(modifier, verticalArrangement = Arrangement.spacedBy(Aurora.spacing.extraSmall)) {
        Text(label, style = Aurora.typography.label, color = ink)
        BasicTextField(
            value = value,
            onValueChange = change,
            modifier = Modifier.fillMaxWidth().then(focus.observer).semantics {
                contentDescription = label
                if (errorText != null) error(errorText)
            },
            enabled = enabled,
            singleLine = singleLine,
            maxLines = if (singleLine) 1 else 6,
            textStyle = Aurora.typography.body.copy(color = if (enabled) colors.textPrimary else colors.textTertiary),
            cursorBrush = SolidColor(ink),
            decorationBox = { editor ->
                decoration(focus.visible) {
                    Box(Modifier.fillMaxWidth().heightIn(min = if (singleLine) 24.dp else 88.dp)) {
                        if (value.isEmpty()) Text(placeholder, color = colors.textTertiary,
                            style = Aurora.typography.body, maxLines = if (singleLine) 1 else 3)
                        editor()
                    }
                }
            },
        )
        if (errorText != null) Text(errorText, color = colors.danger, style = Aurora.typography.caption)
    }
}
