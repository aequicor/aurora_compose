package ru.aequicor.uikit.pages.icons

import ru.aequicor.uikit.gallery.*
import ru.aequicor.uikit.gallery.demos.IconsDemo
import ru.aequicor.uikit.tokens.AuroraStrings

internal val page = Page(
    section = GallerySection.Icons,
    title = label(AuroraStrings.Icons),
    description = label(AuroraStrings.IconsDescription),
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
