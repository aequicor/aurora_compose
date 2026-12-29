package ru.aequicor.uikit.pages.icons

import ru.aequicor.uikit.gallery.*
import ru.aequicor.uikit.gallery.demos.IconsDemo
import ru.aequicor.uikit.gallery.demos.IconsPreview
import ru.aequicor.uikit.tokens.AuroraStrings

internal val page = Page(
    preview = { IconsPreview() },
    section = GallerySection.Icons,
    title = AuroraStrings.Icons,
    keywords = "AuroraIcons",
    searchAliases = AuroraStrings.IconsKeywords,
    description = AuroraStrings.IconsDescription,
    content = { IconsDemo() },
    snippet = { snippet },
    stage = Stage.Grid,
    related = listOf("hover-effect", "icon-button"),
)

private val snippet: String = """
        Icon(
            imageVector = AuroraIcons.Sparkles,
            contentDescription = null,
            tint = Aurora.colors.textSecondary,
            modifier = Modifier.size(16.dp),
        )
    """.trimIndent()
