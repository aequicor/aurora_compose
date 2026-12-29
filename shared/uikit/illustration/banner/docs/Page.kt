package ru.aequicor.uikit.pages.banner

import androidx.compose.foundation.layout.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import ru.aequicor.uikit.gallery.*
import ru.aequicor.uikit.illustrations.AuroraBanner

internal val page = Page(
    thumbnail = { AuroraBanner(Modifier.fillMaxWidth().height(104.dp)) },
    section = GallerySection.Illustration,
    title = Label("Баннер", "Banner"),
    description = Label("Адаптивный пейзаж для обложки статьи.", "A responsive landscape for article covers."),
    content = { AuroraBanner(Modifier.fillMaxWidth().height(200.dp)) },
    snippet = { "AuroraBanner(Modifier.fillMaxWidth().height(200.dp))" },
)
