package ru.aequicor.uikit.pages.typography

import androidx.compose.runtime.Composable
import ru.aequicor.uikit.gallery.*
import ru.aequicor.uikit.gallery.demos.TypographyDemo
import ru.aequicor.uikit.tokens.AuroraStrings

internal val page = Page(
    thumbnail = { androidx.compose.material3.Text("Аа   Gg   42", style = ru.aequicor.uikit.theme.Aurora.typography.display) },
    section = GallerySection.Design,
    title = label(AuroraStrings.Typography),
    description = label(AuroraStrings.TypographyDescription),
    content = { TypographyDemo() },
    snippet = { snippet },
)

private val snippet: String @Composable get() = """
        Text("${AuroraStrings.Display.text}", style = Aurora.typography.display)
        Text("${AuroraStrings.Title.text}", style = Aurora.typography.titleLarge)
        Text("${AuroraStrings.Body.text}", style = Aurora.typography.body)
        Text("${AuroraStrings.Caption.text}", style = Aurora.typography.caption)
    """.trimIndent()
