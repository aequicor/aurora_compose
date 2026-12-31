package ru.aequicor.uikit.composer

import androidx.compose.foundation.layout.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import ru.aequicor.uikit.components.AuroraIconButton
import ru.aequicor.uikit.components.CompactButtonSize
import ru.aequicor.uikit.components.text_fields.outlined.AuroraOutlinedTextField
import ru.aequicor.uikit.icons.AuroraIcons
import ru.aequicor.uikit.theme.Aurora
import ru.aequicor.uikit.i18n.address.AuroraStrings

@Composable
fun AddressField(
    value: String,
    onValueChange: (String) -> Unit,
    label: String,
    clearLabel: String,
    invalidLabel: String,
    modifier: Modifier = Modifier,
) {
    val invalid = value.isNotBlank() && (!value.startsWith("https://") ||
        value.removePrefix("https://").substringBefore('/').isBlank() || value.any { it.isWhitespace() })
    Row(modifier, horizontalArrangement = Arrangement.spacedBy(Aurora.spacing.small),
        verticalAlignment = Alignment.CenterVertically) {
        AuroraOutlinedTextField(value, onValueChange, label, Modifier.weight(1f),
            placeholder = AuroraStrings.SampleAddress.text, errorText = invalidLabel.takeIf { invalid })
        Box(Modifier.size(CompactButtonSize)) {
            if (value.isNotEmpty()) AuroraIconButton(AuroraIcons.Close, clearLabel, { onValueChange("") })
        }
    }
}
