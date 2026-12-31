package ru.aequicor.uikit.pages.colors

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import ru.aequicor.uikit.gallery.*
import ru.aequicor.uikit.gallery.demos.ColorsDemo
import ru.aequicor.uikit.theme.Aurora
import ru.aequicor.uikit.tokens.AuroraStrings

internal val page = Page(
    preview = { MiniSwatches() },
    section = GallerySection.Design,
    title = AuroraStrings.Colors,
    searchAliases = AuroraStrings.ColorsKeywords,
    description = AuroraStrings.ColorsDescription,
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

@Composable
private fun MiniSwatches() {
    val c = Aurora.colors
    Row(horizontalArrangement = Arrangement.spacedBy(5.dp)) {
        for (color in listOf(c.brandGreen, c.brandLapis, c.brandViolet, c.primaryContainer, c.warning, c.danger)) {
            Box(Modifier.size(24.dp, 40.dp).background(color, Aurora.shapes.small))
        }
    }
}
