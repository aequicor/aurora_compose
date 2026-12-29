package ru.aequicor.uikit.pages.templates

import androidx.compose.runtime.Composable
import ru.aequicor.uikit.gallery.*
import ru.aequicor.uikit.gallery.demos.TemplatesDemo
import ru.aequicor.uikit.tokens.AuroraStrings

internal val page = Page(
    section = GallerySection.Composer,
    title = AuroraStrings.Templates,
    keywords = "CatalogTemplate DetailTemplate NavigationShellTemplate",
    searchAliases = AuroraStrings.TemplatesKeywords,
    description = AuroraStrings.TemplatesDescription,
    content = { TemplatesDemo() },
    snippet = { snippet },
)

private val snippet: String @Composable get() = """
        CatalogTemplate(
            title = "${AuroraStrings.CatalogTitle.text}",
            description = "${AuroraStrings.PickCard.text}",
        ) {
            item { CatalogCards(components, onOpenComponent) }
        }

        DetailTemplate(
            tabs = listOf("${AuroraStrings.PreviewTab.text}", "${AuroraStrings.CodeTab.text}"),
            selectedTabIndex = selectedTab,
            onTabSelected = { selectedTab = it },
        ) {
            component.content()
        }
    """.trimIndent()
