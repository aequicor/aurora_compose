package ru.aequicor.uikit.pages.text_fields.material_classic.material_text_field

import androidx.compose.foundation.layout.*
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import ru.aequicor.uikit.components.*
import ru.aequicor.uikit.components.text_fields.material_classic.AuroraMaterialTextField
import ru.aequicor.uikit.gallery.forCode
import ru.aequicor.uikit.theme.Aurora
import ru.aequicor.uikit.tokens.AuroraStrings

@Composable
internal fun MaterialLabelExample() {
    var name by remember { mutableStateOf("") }.forCode("name")
    AuroraMaterialTextField(
        value = name,
        onValueChange = { name = it },
        label = AuroraStrings.Name.text,
        placeholder = AuroraStrings.NameHint.text,
    )
}

@Composable
internal fun MaterialTextFieldRequiredGuideExample() {
    var value by remember { mutableStateOf("") }.forCode("value")
    var submitted by remember { mutableStateOf(false) }.forCode("submitted")
    Column(verticalArrangement = Arrangement.spacedBy(Aurora.spacing.small)) {
        AuroraMaterialTextField(
            value = value,
            onValueChange = { value = it },
            label = AuroraStrings.Name.text,
            placeholder = AuroraStrings.NameHint.text,
            errorText = if (submitted && value.isBlank()) AuroraStrings.EnterValue.text else null,
        )
        AuroraButton(AuroraStrings.Save.text, onClick = { submitted = true })
        if (submitted && value.isNotBlank()) Text(AuroraStrings.Done.text)
    }
}
