package ru.aequicor.uikit.pages.banner

import androidx.compose.foundation.layout.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import ru.aequicor.uikit.gallery.*
import ru.aequicor.uikit.illustrations.AuroraBanner
import ru.aequicor.uikit.tokens.AuroraStrings

internal val page = Page(
    preview = { AuroraBanner(Modifier.fillMaxWidth().height(104.dp)) },
    section = GallerySection.Illustration,
    title = AuroraStrings.Banner,
    searchAliases = AuroraStrings.BannerKeywords,
    description = AuroraStrings.BannerDescription,
    content = { AuroraBanner(Modifier.fillMaxWidth().height(200.dp)) },
    snippet = { "AuroraBanner(Modifier.fillMaxWidth().height(200.dp))" },
)
