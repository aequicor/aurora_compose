package ru.aequicor.uikit.components.text_fields.filled

import androidx.compose.foundation.layout.*
import androidx.compose.material3.Icon
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.dp
import ru.aequicor.uikit.icons.AuroraIcons
import ru.aequicor.uikit.primitives.*
import ru.aequicor.uikit.theme.Aurora
import ru.aequicor.uikit.i18n.fields_filled.AuroraStrings
import ru.aequicor.uikit.tokens.FieldBorder
import ru.aequicor.uikit.tokens.FieldFocus

@Composable
fun AuroraFilledTextField(
    value: String,
    onValueChange: (String) -> Unit,
    label: String,
    modifier: Modifier = Modifier,
    placeholder: String = "",
    errorText: String? = null,
    enabled: Boolean = true,
    border: FieldBorder = FieldBorder.None,
    focusIndicator: FieldFocus = Aurora.focus.fieldFocus,
    leadingIcon: ImageVector? = null,
    clearable: Boolean = true,
) {
    val requester = remember { FocusRequester() }
    FieldInput(
        value, onValueChange, label, modifier, placeholder, errorText, enabled, border, focusIndicator,
        filled = true, editorModifier = Modifier.focusRequester(requester),
        leading = leadingIcon?.let { icon -> {
            Icon(icon, null, Modifier.padding(start = 15.dp, end = 9.dp).size(20.dp), tint = Aurora.colors.fieldLabel)
        } },
        trailing = if (!clearable) null else {
            {
                if (value.isEmpty()) Spacer(Modifier.size(44.dp))
                else FieldAction(AuroraIcons.FieldClear, AuroraStrings.Clear.text, enabled) {
                    onValueChange("")
                    requester.requestFocus()
                }
            }
        },
    )
}
