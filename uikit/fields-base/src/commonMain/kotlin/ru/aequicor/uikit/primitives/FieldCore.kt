package ru.aequicor.uikit.primitives

import ru.aequicor.uikit.tokens.AuroraInternalApi
import androidx.compose.foundation.layout.*
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import ru.aequicor.uikit.motion.smoothContentSize
import ru.aequicor.uikit.theme.Aurora
import ru.aequicor.uikit.tokens.FieldBorder
import ru.aequicor.uikit.tokens.FieldFocus

@Composable
@AuroraInternalApi
fun FieldCore(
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
    decorated: Boolean = false,
) {
    if (decorated && singleLine) {
        FieldInput(value, onValueChange, label, modifier, placeholder, errorText, enabled, border, focusIndicator)
        return
    }
    val colors = Aurora.colors
    val ink = when {
        !enabled -> colors.textTertiary
        errorText != null -> colors.danger
        else -> colors.textSecondary
    }
    Column(modifier) {
        Text(label, Modifier.padding(bottom = Aurora.spacing.extraSmall), style = Aurora.typography.label, color = ink)
        AuroraTextInput(
            value, onValueChange, label = label, errorText = errorText, enabled = enabled,
            singleLine = singleLine, border = border, focusIndicator = focusIndicator,
        ) { _, editor ->
            val padding = if (border == FieldBorder.Outline) Aurora.spacing.medium else Aurora.spacing.small
            Box(Modifier.padding(padding).fillMaxWidth().heightIn(min = if (singleLine) 24.dp else 88.dp)) {
                if (value.isEmpty()) Text(placeholder, color = colors.textTertiary,
                    style = Aurora.typography.body, maxLines = if (singleLine) 1 else 3)
                editor()
            }
        }
        FieldError(errorText)
    }
}

/** Include the gap in the animated slot so an empty error occupies no space. */
@Composable
@AuroraInternalApi
fun FieldError(message: String?) {
    Box(Modifier.fillMaxWidth().smoothContentSize()) {
        if (message != null) {
            Text(message, Modifier.padding(top = Aurora.spacing.extraSmall),
                color = Aurora.colors.danger, style = Aurora.typography.caption)
        }
    }
}
