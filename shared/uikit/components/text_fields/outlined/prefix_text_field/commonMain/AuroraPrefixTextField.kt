package ru.aequicor.uikit.components.text_fields.outlined

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import ru.aequicor.uikit.primitives.*
import ru.aequicor.uikit.theme.Aurora
import ru.aequicor.uikit.tokens.FieldBorder
import ru.aequicor.uikit.tokens.FieldFocus

@Composable
fun AuroraPrefixTextField(
    value: String,
    onValueChange: (String) -> Unit,
    label: String,
    modifier: Modifier = Modifier,
    placeholder: String = "",
    errorText: String? = null,
    enabled: Boolean = true,
    border: FieldBorder = Aurora.focus.outlinedBorder,
    focusIndicator: FieldFocus = Aurora.focus.fieldFocus,
    prefix: String = "https://",
) {
    FieldInput(
        value, { next ->
            val text = when {
                prefix.isNotEmpty() && next.startsWith(prefix, ignoreCase = true) -> next.drop(prefix.length)
                prefix == "https://" && next.startsWith("http://", ignoreCase = true) -> next.drop(7)
                else -> next
            }
            onValueChange(text)
        }, label, modifier, placeholder, errorText, enabled, border, focusIndicator,
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Uri),
        leading = {
            val space = Aurora.spacing
            Row(Modifier.height(48.dp).clip(Aurora.shapes.fieldPrefix)
                .background(Aurora.colors.fieldFill), verticalAlignment = Alignment.CenterVertically) {
                Text(prefix, Modifier.widthIn(max = 130.dp).padding(start = space.medium + 1.dp, end = space.medium),
                    style = Aurora.typography.fieldText.copy(letterSpacing = (-0.35).sp), color = Aurora.colors.fieldLabel,
                    maxLines = 1, overflow = TextOverflow.Ellipsis)
                Box(Modifier.width(1.dp).fillMaxHeight().background(Aurora.colors.fieldDivider))
            }
            Spacer(Modifier.width(space.small + 1.dp))
        },
    )
}
