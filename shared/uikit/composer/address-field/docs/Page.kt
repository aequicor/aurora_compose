package ru.aequicor.uikit.pages.address_field

import androidx.compose.foundation.layout.widthIn
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import ru.aequicor.uikit.composer.AddressField
import ru.aequicor.uikit.gallery.*

internal val page = Page(
    thumbnail = { MiniLabel("https://", ru.aequicor.uikit.icons.AuroraIcons.Link) },
    section = GallerySection.Composer,
    title = Label("Поле адреса", "Address field"),
    description = Label("Строка адреса с проверкой префикса HTTPS и очисткой.", "An address bar with an HTTPS prefix check and a clear button."),
    content = {
        var address by remember { mutableStateOf("https://example.org") }
        AddressField(address, { address = it }, Label("Адрес", "Address").text,
            Label("Очистить адрес", "Clear address").text,
            Label("Укажите адрес с https://", "Enter an https:// address").text,
            Modifier.widthIn(max = 420.dp))
    },
    snippet = { """
        var address by remember { mutableStateOf("") }
        AddressField(address, { address = it }, "URL", "Clear", "Use https://")
    """.trimIndent() },
    related = listOf("outlined-text-field", "icon-button"),
)
