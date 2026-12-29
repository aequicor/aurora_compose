package ru.aequicor.uikit.pages.templates

import androidx.compose.runtime.Composable
import ru.aequicor.uikit.gallery.*
import ru.aequicor.uikit.gallery.demos.TemplatesDemo
import ru.aequicor.uikit.tokens.AuroraStrings

internal val page = Page(
    thumbnail = { TemplatesDemo() },
    section = GallerySection.Composer,
    title = label(AuroraStrings.Templates),
    description = label(AuroraStrings.TemplatesDescription),
    content = { TemplatesDemo() },
    snippet = { snippet },
)

private val snippet: String @Composable get() = """
        CatalogTemplate(
            title = "${AuroraStrings.CatalogTitle.text}",
            description = "${AuroraStrings.PickCard.text}",
        ) {
            items(components) { component ->
                ComponentCard(component = component, onClick = { })
            }
        }

        DetailTemplate(
            title = component.title,
            description = component.description,
            tabs = listOf("${AuroraStrings.PreviewTab.text}", "${AuroraStrings.CodeTab.text}"),
            selectedTabIndex = selectedTab,
            onTabSelected = { selectedTab = it },
        ) {
            component.content()
        }
    """.trimIndent()
