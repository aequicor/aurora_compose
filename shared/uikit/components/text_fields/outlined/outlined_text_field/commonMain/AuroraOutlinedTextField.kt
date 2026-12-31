package ru.aequicor.uikit.components.text_fields.outlined

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import ru.aequicor.uikit.primitives.FieldCore
import ru.aequicor.uikit.theme.Aurora
import ru.aequicor.uikit.tokens.FieldBorder
import ru.aequicor.uikit.tokens.FieldFocus

@Composable
fun AuroraOutlinedTextField(
    value: String,
    onValueChange: (String) -> Unit,
    label: String,
    modifier: Modifier = Modifier,
    placeholder: String = "",
    errorText: String? = null,
    enabled: Boolean = true,
    border: FieldBorder = Aurora.focus.outlinedBorder,
    focusIndicator: FieldFocus = Aurora.focus.fieldFocus,
) {
    FieldCore(
        value, onValueChange, label, modifier, placeholder, errorText, enabled,
        singleLine = true, decorated = true, border = border, focusIndicator = focusIndicator,
    )
}
