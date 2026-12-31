package ru.aequicor.uikit.pages.text_fields.filled.filled_text_field

import androidx.compose.foundation.layout.*
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import ru.aequicor.uikit.components.*
import ru.aequicor.uikit.components.text_fields.filled.AuroraFilledTextField
import ru.aequicor.uikit.gallery.forCode
import ru.aequicor.uikit.icons.AuroraIcons
import ru.aequicor.uikit.theme.Aurora
import ru.aequicor.uikit.tokens.AuroraStrings

@Composable
internal fun FilledClearExample() {
    val initial = AuroraStrings.FieldCityValue.text
    var city by remember(initial) { mutableStateOf(initial) }.forCode("city")
    AuroraFilledTextField(
        value = city,
        onValueChange = { city = it },
        label = AuroraStrings.FieldCity.text,
        leadingIcon = AuroraIcons.Location,
        clearable = true,
    )
}

@Composable
internal fun FilledTextFieldRequiredGuideExample() {
    var value by remember { mutableStateOf("") }.forCode("value")
    var submitted by remember { mutableStateOf(false) }.forCode("submitted")
    Column(verticalArrangement = Arrangement.spacedBy(Aurora.spacing.small)) {
        AuroraFilledTextField(
            value = value,
            onValueChange = { value = it },
            label = AuroraStrings.FieldCity.text,
            placeholder = AuroraStrings.FieldCityHint.text,
            errorText = if (submitted && value.isBlank()) AuroraStrings.EnterValue.text else null,
        )
        AuroraButton(AuroraStrings.Save.text, onClick = { submitted = true })
        if (submitted && value.isNotBlank()) Text(AuroraStrings.Done.text)
    }
}
