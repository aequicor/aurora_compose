package ru.aequicor.uikit.gallery

import ru.aequicor.uikit.tokens.AuroraStrings
import ru.aequicor.uikit.tokens.GalleryLanguage

/** Keep the assembled chat in Widgets. Its reusable parts share this catalog group. */
internal val aiChat = GalleryGroup(GallerySection.Components, "ai-chat", AuroraStrings.AiChat)
internal val aiChatItems = aiChat.child("items", AuroraStrings.AiChatParts)
internal val selectionControls = GalleryGroup(GallerySection.Components, "selection", AuroraStrings.SelectionControls)

/** A group is shared by its pages. Only the pages themselves get component IDs. */
class GalleryGroup private constructor(
    val section: GallerySection,
    val id: String,
    val title: Label,
    val parent: GalleryGroup?,
) {
    constructor(section: GallerySection, id: String, title: Label) : this(section, id, title, null)

    init { require(id.matches(Regex("[a-z][a-z0-9]*(?:-[a-z0-9]+)*"))) }

    val path: List<GalleryGroup> = parent?.path.orEmpty() + this
    val key: String = (parent?.key ?: section.name) + "/" + id

    fun child(id: String, title: Label) = GalleryGroup(section, id, title, this)
}

/** Build after filtering so empty branches disappear and counts include only matching pages. */
internal sealed interface CatalogItem {
    val key: String
    val title: Label

    class Leaf(val entry: ComponentSpec) : CatalogItem {
        override val key get() = entry.id
        override val title get() = entry.page.title
    }

    class Branch(
        val group: GalleryGroup,
        val entries: List<ComponentSpec>,
        val children: List<CatalogItem>,
    ) : CatalogItem {
        override val key get() = group.key
        override val title get() = group.title
    }
}

internal fun catalogItems(entries: List<ComponentSpec>, language: GalleryLanguage? = null): List<CatalogItem> {
    val order = if (language != null && entries.firstOrNull()?.section?.alphabetical == true) {
        compareBy<CatalogItem, String>(titleComparator(language.code)) { it.title.resolve(language) }.thenBy { it.key }
    } else null
    return catalogItems(entries, 0, order)
}

private fun catalogItems(entries: List<ComponentSpec>, depth: Int, order: Comparator<CatalogItem>?): List<CatalogItem> {
    val children = entries.groupBy { it.page.group?.path?.getOrNull(depth) }
    val items = buildList {
        val seen = mutableSetOf<GalleryGroup>()
        for (entry in entries) {
            val group = entry.page.group?.path?.getOrNull(depth)
            if (group == null) add(CatalogItem.Leaf(entry))
            else if (seen.add(group)) {
                val pages = children.getValue(group)
                add(CatalogItem.Branch(group, pages, catalogItems(pages, depth + 1, order)))
            }
        }
    }
    return if (order == null) items else items.sortedWith(order)
}
