package ru.aequicor.uikit.pages.spacing

import androidx.compose.runtime.Composable
import ru.aequicor.uikit.gallery.*
import ru.aequicor.uikit.gallery.demos.SpacingDemo
import ru.aequicor.uikit.tokens.AuroraStrings

internal val page = Page(
    section = GallerySection.Design,
    title = label(AuroraStrings.Spacing),
    description = label(AuroraStrings.SpacingDescription),
    content = { SpacingDemo() },
    snippet = { snippet },
)

private val snippet: String @Composable get() = """
        Column(
            verticalArrangement = Arrangement.spacedBy(Aurora.spacing.medium),
        ) {
            Text("${AuroraStrings.First.text}")
            Spacer(Modifier.height(Aurora.spacing.large))
            Text("${AuroraStrings.Second.text}")
        }
    """.trimIndent()
