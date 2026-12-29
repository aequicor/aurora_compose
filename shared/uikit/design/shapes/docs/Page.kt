package ru.aequicor.uikit.pages.shapes

import ru.aequicor.uikit.gallery.*
import ru.aequicor.uikit.gallery.demos.ShapesDemo
import ru.aequicor.uikit.tokens.AuroraStrings

internal val page = Page(
    section = GallerySection.Design,
    title = AuroraStrings.Shapes,
    searchAliases = AuroraStrings.ShapesKeywords,
    description = AuroraStrings.ShapesDescription,
    content = { ShapesDemo() },
    snippet = { snippet },
)

private val snippet: String = """
        Box(
            modifier = Modifier
                .size(32.dp)
                .background(Aurora.colors.primaryContainer, Aurora.shapes.rounded(14.dp)),
        )
        Box(
            modifier = Modifier
                .size(32.dp)
                .background(Aurora.colors.primary, Aurora.shapes.pill),
        )
    """.trimIndent()
