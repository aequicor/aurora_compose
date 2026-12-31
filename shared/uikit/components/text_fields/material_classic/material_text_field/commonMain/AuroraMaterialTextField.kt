package ru.aequicor.uikit.components.text_fields.material_classic

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import ru.aequicor.uikit.primitives.MaterialFieldCore
import ru.aequicor.uikit.theme.Aurora
import ru.aequicor.uikit.tokens.FieldBorder
import ru.aequicor.uikit.tokens.FieldFocus

@Composable
fun AuroraMaterialTextField(
    value: String,
    onValueChange: (String) -> Unit,
    label: String,
    modifier: Modifier = Modifier,
    placeholder: String = "",
    errorText: String? = null,
    enabled: Boolean = true,
    border: FieldBorder = Aurora.focus.materialBorder,
    focusIndicator: FieldFocus = Aurora.focus.fieldFocus,
) {
    MaterialFieldCore(
        value, onValueChange, label, modifier, placeholder, errorText, enabled,
        singleLine = true, border = border, focusIndicator = focusIndicator,
    )
}
