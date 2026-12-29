package ru.aequicor.uikit.components

import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import ru.aequicor.uikit.primitives.FieldCore
import ru.aequicor.uikit.theme.Aurora
import ru.aequicor.uikit.tokens.AuroraDepth

@Composable
fun AuroraOutlinedTextField(
    value: String,
    onValueChange: (String) -> Unit,
    label: String,
    modifier: Modifier = Modifier,
    placeholder: String = "",
    errorText: String? = null,
    enabled: Boolean = true,
) {
    FieldCore(value, onValueChange, label, modifier, placeholder, errorText, enabled, singleLine = true) { keyboardFocus, input ->
        val outline = when {
            errorText != null -> Aurora.colors.danger
            keyboardFocus -> Aurora.colors.primary
            else -> Aurora.colors.borderStrong
        }
        Box(Modifier.border(if (keyboardFocus) AuroraDepth.focusRing else AuroraDepth.hairline, outline, Aurora.shapes.medium)
            .padding(Aurora.spacing.medium)) { input() }
    }
}
