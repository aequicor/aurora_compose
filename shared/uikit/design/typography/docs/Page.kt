package ru.aequicor.uikit.pages.typography

import androidx.compose.foundation.layout.width
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextAlign
import ru.aequicor.uikit.gallery.*
import ru.aequicor.uikit.gallery.demos.TypographyDemo
import ru.aequicor.uikit.theme.Aurora
import ru.aequicor.uikit.tokens.AuroraStrings

internal val page = Page(
    preview = {
        val style = Aurora.typography.display
        val sample = AuroraStrings.SampleGlyphs
        Text(sample.text, Modifier.width(sample.widestLabel(style)), style = style, textAlign = TextAlign.Center)
    },
    section = GallerySection.Design,
    title = AuroraStrings.Typography,
    searchAliases = AuroraStrings.TypographyKeywords,
    description = AuroraStrings.TypographyDescription,
    content = { TypographyDemo() },
    snippet = { snippet },
)

private val snippet: String @Composable get() = """
        Text("${AuroraStrings.Display.text}", style = Aurora.typography.display)
        Text("${AuroraStrings.Title.text}", style = Aurora.typography.titleLarge)
        Text("${AuroraStrings.Body.text}", style = Aurora.typography.body)
        Text("${AuroraStrings.Caption.text}", style = Aurora.typography.caption)
    """.trimIndent()
