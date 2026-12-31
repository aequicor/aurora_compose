package ru.aequicor.uikit.pages.text_fields.outlined.floating_text_field

import androidx.compose.foundation.layout.*
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import ru.aequicor.uikit.components.*
import ru.aequicor.uikit.components.text_fields.outlined.AuroraFloatingTextField
import ru.aequicor.uikit.gallery.forCode
import ru.aequicor.uikit.theme.Aurora
import ru.aequicor.uikit.tokens.AuroraStrings

@Composable
internal fun FloatingFocusExample() {
    var email by remember { mutableStateOf("") }.forCode("email")
    AuroraFloatingTextField(
        value = email,
        onValueChange = { email = it },
        label = AuroraStrings.FieldMail.text,
        placeholder = "name@example.com",
    )
}

@Composable
internal fun FloatingTextFieldRequiredGuideExample() {
    var value by remember { mutableStateOf("") }.forCode("value")
    var submitted by remember { mutableStateOf(false) }.forCode("submitted")
    Column(verticalArrangement = Arrangement.spacedBy(Aurora.spacing.small)) {
        AuroraFloatingTextField(
            value = value,
            onValueChange = { value = it },
            label = AuroraStrings.FieldMail.text,
            placeholder = "name@example.com",
            errorText = if (submitted && value.isBlank()) AuroraStrings.EnterValue.text else null,
        )
        AuroraButton(AuroraStrings.Save.text, onClick = { submitted = true })
        if (submitted && value.isNotBlank()) Text(AuroraStrings.Done.text)
    }
}
