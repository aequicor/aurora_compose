package ru.aequicor.uikit.pages.text_fields.underlined.underlined_text_field

import androidx.compose.foundation.layout.*
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import ru.aequicor.uikit.components.*
import ru.aequicor.uikit.components.text_fields.underlined.AuroraUnderlinedTextField
import ru.aequicor.uikit.gallery.forCode
import ru.aequicor.uikit.theme.Aurora
import ru.aequicor.uikit.tokens.AuroraStrings

@Composable
internal fun UnderlineProfileExample() {
    val initial = AuroraStrings.FieldJobValue.text
    var job by remember(initial) { mutableStateOf(initial) }.forCode("job")
    AuroraUnderlinedTextField(job, { job = it }, label = AuroraStrings.FieldJob.text)
}

@Composable
internal fun UnderlinedTextFieldRequiredGuideExample() {
    var value by remember { mutableStateOf("") }.forCode("value")
    var submitted by remember { mutableStateOf(false) }.forCode("submitted")
    Column(verticalArrangement = Arrangement.spacedBy(Aurora.spacing.small)) {
        AuroraUnderlinedTextField(
            value = value,
            onValueChange = { value = it },
            label = AuroraStrings.FieldJob.text,
            placeholder = AuroraStrings.NameHint.text,
            errorText = if (submitted && value.isBlank()) AuroraStrings.EnterValue.text else null,
        )
        AuroraButton(AuroraStrings.Save.text, onClick = { submitted = true })
        if (submitted && value.isNotBlank()) Text(AuroraStrings.Done.text)
    }
}
