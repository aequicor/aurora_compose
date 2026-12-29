package ru.aequicor.uikit.pages.illustrations

import androidx.compose.foundation.layout.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import ru.aequicor.uikit.gallery.*
import ru.aequicor.uikit.gallery.demos.IllustrationsDemo
import ru.aequicor.uikit.illustrations.EmptyTasksIllustration
import ru.aequicor.uikit.tokens.AuroraStrings

internal val page = Page(
    preview = { EmptyTasksIllustration(Modifier.fillMaxWidth().height(80.dp)) },
    section = GallerySection.Illustration,
    title = AuroraStrings.Illustrations,
    searchAliases = AuroraStrings.IllustrationsKeywords,
    description = AuroraStrings.IllustrationsDescription,
    content = { IllustrationsDemo() },
    snippet = { snippet },
)

private val snippet: String = """
        AuroraBlobs(
            modifier = Modifier
                .fillMaxWidth()
                .height(120.dp)
                .clip(Aurora.shapes.medium),
        )

        EmptyTasksIllustration(
            modifier = Modifier
                .fillMaxWidth()
                .height(96.dp),
        )
    """.trimIndent()
