package ru.aequicor.uikit.components.text_fields.outlined

import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.*
import ru.aequicor.uikit.icons.AuroraIcons
import ru.aequicor.uikit.primitives.*
import ru.aequicor.uikit.theme.Aurora
import ru.aequicor.uikit.i18n.fields_outlined.AuroraStrings
import ru.aequicor.uikit.tokens.FieldBorder
import ru.aequicor.uikit.tokens.FieldFocus

@Composable
fun AuroraPasswordTextField(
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
    var revealed by remember(enabled) { mutableStateOf(false) }
    val masked = !enabled || !revealed
    PasswordInputSession {
        FieldInput(
            value, onValueChange, label, modifier, placeholder, errorText, enabled, border, focusIndicator,
            transformation = if (masked) PasswordVisualTransformation() else VisualTransformation.None,
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
            trailing = {
                FieldAction(if (revealed) AuroraIcons.EyeOff else AuroraIcons.Eye,
                    if (revealed) AuroraStrings.MaskPassword.text else AuroraStrings.RevealPassword.text, enabled) {
                    revealed = !revealed
                }
            },
        )
    }
}

@Composable
internal expect fun PasswordInputSession(content: @Composable () -> Unit)
