package ru.aequicor.uikit.components

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import ru.aequicor.uikit.primitives.FieldCore
import ru.aequicor.uikit.theme.Aurora

@Composable
fun AuroraPlainTextField(
    value: String,
    onValueChange: (String) -> Unit,
    label: String,
    modifier: Modifier = Modifier,
    placeholder: String = "",
    errorText: String? = null,
    enabled: Boolean = true,
) {
    FieldCore(value, onValueChange, label, modifier, placeholder, errorText, enabled, singleLine = true) { _, input ->
        Box(Modifier.padding(vertical = Aurora.spacing.small)) { input() }
    }
}
