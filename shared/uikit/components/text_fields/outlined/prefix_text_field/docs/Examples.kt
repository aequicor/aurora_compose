package ru.aequicor.uikit.pages.text_fields.outlined.prefix_text_field

import androidx.compose.foundation.layout.*
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import ru.aequicor.uikit.components.text_fields.outlined.AuroraPrefixTextField
import ru.aequicor.uikit.gallery.forCode
import ru.aequicor.uikit.theme.Aurora
import ru.aequicor.uikit.tokens.AuroraStrings

@Composable
internal fun PrefixPasteExample() {
    var domain by remember { mutableStateOf("") }.forCode("domain")
    Column(verticalArrangement = Arrangement.spacedBy(Aurora.spacing.small)) {
        AuroraPrefixTextField(
            value = domain,
            onValueChange = { domain = it },
            label = AuroraStrings.FieldSite.text,
            placeholder = "example.com/docs",
        )
        Text("value = " + domain)
    }
}

@Composable
internal fun PrefixSaveExample() {
    val scheme = "https://"
    var domain by remember { mutableStateOf("example.com") }.forCode("domain")
    Column(verticalArrangement = Arrangement.spacedBy(Aurora.spacing.small)) {
        AuroraPrefixTextField(
            value = domain,
            onValueChange = { domain = it },
            label = AuroraStrings.FieldSite.text,
            prefix = scheme,
        )
        if (domain.isNotBlank()) Text(scheme + domain.trim())
    }
}
