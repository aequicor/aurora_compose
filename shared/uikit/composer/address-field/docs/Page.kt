package ru.aequicor.uikit.pages.address_field

import androidx.compose.foundation.layout.widthIn
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import ru.aequicor.uikit.composer.AddressField
import ru.aequicor.uikit.gallery.*
import ru.aequicor.uikit.tokens.AuroraStrings

internal val page = Page(
    section = GallerySection.Composer,
    title = AuroraStrings.AddressField,
    keywords = "AddressField",
    searchAliases = AuroraStrings.AddressKeywords,
    description = AuroraStrings.AddressDescription,
    content = {
        val sample = AuroraStrings.SampleAddress.text
        var address by remember { mutableStateOf(sample) }
        AddressField(address, { address = it }, AuroraStrings.Address.text,
            AuroraStrings.ClearAddress.text,
            AuroraStrings.InvalidAddress.text,
            Modifier.widthIn(max = 420.dp))
    },
    snippet = { """
        var address by remember { mutableStateOf("") }
        AddressField(address, { address = it }, "${AuroraStrings.Address.text}", "${AuroraStrings.ClearAddress.text}", "${AuroraStrings.InvalidAddress.text}")
    """.trimIndent() },
    related = listOf("outlined-text-field", "icon-button"),
)
