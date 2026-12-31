package ru.aequicor.uikit.components.text_fields.outlined

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import ru.aequicor.uikit.motion.fieldLabelLift
import ru.aequicor.uikit.primitives.*
import ru.aequicor.uikit.theme.Aurora
import ru.aequicor.uikit.tokens.FieldBorder
import ru.aequicor.uikit.tokens.FieldFocus

@Composable
fun AuroraFloatingTextField(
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
    val focus = rememberFocusVisibility()
    val raised = value.isNotEmpty() || (focus.focused && !focus.visible)
    val lift = fieldLabelLift(raised)
    val colors = Aurora.colors
    val style = Aurora.typography.fieldLabel
    FieldInput(
        value, onValueChange, label, modifier.padding(top = 26.dp), if (raised) placeholder else "", errorText,
        enabled, border, focusIndicator, showLabel = false, editorModifier = focus.observer,
        overlay = {
            Text(label, Modifier.align(Alignment.CenterStart).padding(start = 10.dp, end = 12.dp)
                .offset(y = (-23 * lift).dp)
                .background(colors.background.copy(alpha = lift)).padding(horizontal = 5.dp),
                style = style.copy(fontSize = (16 - 3 * lift).sp, fontWeight = FontWeight.Normal, letterSpacing = 0.sp),
                maxLines = 1, overflow = TextOverflow.Ellipsis,
                color = when {
                    !enabled -> colors.textTertiary
                    errorText != null -> colors.danger
                    else -> colors.fieldLabel
                })
        },
    )
}
