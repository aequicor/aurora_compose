package ru.aequicor.uikit.pages.colors

import ru.aequicor.uikit.gallery.*
import ru.aequicor.uikit.gallery.demos.ColorsDemo
import ru.aequicor.uikit.tokens.AuroraStrings

internal val page = Page(
    thumbnail = { MiniSwatches() },
    section = GallerySection.Design,
    title = label(AuroraStrings.Colors),
    description = label(AuroraStrings.ColorsDescription),
    content = { ColorsDemo() },
    snippet = { snippet },
)

private val snippet: String = """
        val colors = Aurora.colors

        Box(
            modifier = Modifier
                .size(30.dp)
                .background(colors.primary, Aurora.shapes.small),
        )
    """.trimIndent()
