package ru.aequicor.uikit.pages.text_fields.outlined.password_text_field

import androidx.compose.foundation.layout.*
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import ru.aequicor.uikit.components.*
import ru.aequicor.uikit.components.text_fields.outlined.AuroraPasswordTextField
import ru.aequicor.uikit.gallery.forCode
import ru.aequicor.uikit.theme.Aurora
import ru.aequicor.uikit.tokens.AuroraStrings

@Composable
internal fun PasswordMaskExample() {
    var password by remember { mutableStateOf("") }
    AuroraPasswordTextField(
        value = password,
        onValueChange = { password = it },
        label = AuroraStrings.FieldPassword.text,
    )
}

@Composable
internal fun PasswordTextFieldRequiredGuideExample() {
    var value by remember { mutableStateOf("") }
    var submitted by remember { mutableStateOf(false) }.forCode("submitted")
    Column(verticalArrangement = Arrangement.spacedBy(Aurora.spacing.small)) {
        AuroraPasswordTextField(
            value = value,
            onValueChange = { value = it },
            label = AuroraStrings.FieldPassword.text,
            placeholder = "",
            errorText = if (submitted && value.isBlank()) AuroraStrings.EnterValue.text else null,
        )
        AuroraButton(AuroraStrings.Save.text, onClick = { submitted = true })
        if (submitted && value.isNotBlank()) Text(AuroraStrings.Done.text)
    }
}
