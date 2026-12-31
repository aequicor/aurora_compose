package ru.aequicor.uikit.pages.text_fields.plain.plain_text_field

import androidx.compose.foundation.layout.*
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import ru.aequicor.uikit.components.*
import ru.aequicor.uikit.components.text_fields.plain.AuroraPlainTextField
import ru.aequicor.uikit.gallery.forCode
import ru.aequicor.uikit.theme.Aurora
import ru.aequicor.uikit.tokens.AuroraStrings

@Composable
internal fun PlainEditExample() {
    val initial = AuroraStrings.FieldStudio.text
    var saved by remember(initial) { mutableStateOf(initial) }.forCode("saved")
    var draft by remember { mutableStateOf(saved) }.forCode("draft")
    Column(verticalArrangement = Arrangement.spacedBy(Aurora.spacing.small)) {
        AuroraPlainTextField(draft, { draft = it }, label = AuroraStrings.Name.text)
        FlowRow(horizontalArrangement = Arrangement.spacedBy(Aurora.spacing.small)) {
            AuroraButton(AuroraStrings.ButtonCancel.text, { draft = saved }, style = AuroraButtonStyle.Ghost)
            AuroraButton(AuroraStrings.Save.text, { saved = draft })
        }
    }
}

@Composable
internal fun PlainTextFieldRequiredGuideExample() {
    var value by remember { mutableStateOf("") }.forCode("value")
    var submitted by remember { mutableStateOf(false) }.forCode("submitted")
    Column(verticalArrangement = Arrangement.spacedBy(Aurora.spacing.small)) {
        AuroraPlainTextField(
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
