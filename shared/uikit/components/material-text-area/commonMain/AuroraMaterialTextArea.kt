package ru.aequicor.uikit.components

import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.Text
import androidx.compose.material3.TextField
import androidx.compose.material3.TextFieldDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.error
import androidx.compose.ui.semantics.semantics
import ru.aequicor.uikit.primitives.FocusVisibility
import ru.aequicor.uikit.theme.Aurora

@Composable
fun AuroraMaterialTextArea(
    value: String,
    onValueChange: (String) -> Unit,
    label: String,
    modifier: Modifier = Modifier,
    placeholder: String = "",
    errorText: String? = null,
    enabled: Boolean = true,
) {
    val colors = Aurora.colors
    val focus = remember { FocusVisibility() }
    TextField(
        value = value,
        onValueChange = onValueChange,
        label = { Text(label) },
        modifier = modifier.fillMaxWidth().then(focus.observer).semantics { if (errorText != null) error(errorText) },
        placeholder = { Text(placeholder) },
        enabled = enabled,
        isError = errorText != null,
        supportingText = errorText?.let { message -> { Text(message, color = colors.danger) } },
        textStyle = Aurora.typography.body,
        singleLine = false,
        minLines = 3,
        maxLines = 6,
        colors = TextFieldDefaults.colors(
            focusedTextColor = colors.textPrimary, unfocusedTextColor = colors.textPrimary,
            errorTextColor = colors.textPrimary, disabledTextColor = colors.textTertiary,
            focusedContainerColor = colors.surfaceInset, unfocusedContainerColor = colors.surfaceInset,
            errorContainerColor = colors.surfaceInset, disabledContainerColor = colors.surfaceInset,
            focusedIndicatorColor = if (focus.visible) colors.primary else colors.borderStrong,
            unfocusedIndicatorColor = colors.borderStrong,
            errorIndicatorColor = colors.danger, disabledIndicatorColor = colors.border,
            focusedLabelColor = colors.primary, unfocusedLabelColor = colors.textSecondary,
            disabledLabelColor = colors.textTertiary, errorLabelColor = colors.danger,
            cursorColor = colors.primary, errorCursorColor = colors.danger,
            focusedPlaceholderColor = colors.textTertiary, unfocusedPlaceholderColor = colors.textTertiary,
        ),
    )
}
