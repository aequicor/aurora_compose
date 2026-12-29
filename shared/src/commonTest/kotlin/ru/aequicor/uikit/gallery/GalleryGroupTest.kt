package ru.aequicor.uikit.gallery

import kotlin.test.*
import ru.aequicor.uikit.tokens.AuroraStrings
import ru.aequicor.uikit.tokens.GalleryLanguage

class GalleryGroupTest {
    @Test
    fun groupsKeepPageIdentityAndInheritSearchTerms() {
        val section = GalleryCatalog.bySection(GallerySection.Components)
        val fields = catalogItems(section).filterIsInstance<CatalogItem.Branch>().single { it.group.id == "text-fields" }
        assertEquals(GalleryCatalog.byGroup(fields.group), fields.entries)
        val styles = fields.children.filterIsInstance<CatalogItem.Branch>()
        val expected = mapOf(
            "outlined" to listOf("outlined-text-field", "outlined-text-area", "floating-text-field",
                "prefix-text-field", "password-text-field", "tags-text-field"),
            "underlined" to listOf("underlined-text-field", "underlined-text-area"),
            "material-classic" to listOf("material-text-field", "material-text-area"),
            "plain" to listOf("plain-text-field", "plain-text-area"),
            "filled" to listOf("filled-text-field", "search-text-field"),
        )
        assertEquals(expected.keys.toList(), styles.map { it.group.id })
        assertEquals(fields.entries, styles.flatMap { it.entries }, "Every field must belong to exactly one subgroup")
        for (style in styles) {
            assertEquals(expected.getValue(style.group.id), style.entries.map { it.id })
            assertEquals(style.entries, GalleryCatalog.byGroup(style.group))
            for (language in GalleryLanguage.entries) {
                val query = style.group.path.joinToString(" ") { it.title.resolve(language) }
                assertTrue(style.entries.all { it.matches(query, language) })
            }
        }
        assertEquals(fields.entries, section.filter { it.matches("текстовые поля") })
        assertEquals(2, section.count { it.matches("text fields material classic") })
        assertNull(GalleryCatalog.requireById("motion-material-text-field").page.group)
        val matches = fields.entries.filter { it.matches("underlined textarea") }
        val filtered = catalogItems(matches).single() as CatalogItem.Branch
        val child = filtered.children.single() as CatalogItem.Branch
        assertEquals("underlined-text-area", (child.children.single() as CatalogItem.Leaf).entry.id)
    }

    @Test
    fun groupsCanContainPagesAndDeeperBranchesButCannotCrossSectionsOrConflict() {
        val base = GalleryCatalog.requireById("button").page.copy(related = emptyList())
        val root = GalleryGroup(base.section, "example", AuroraStrings.Components)
        val nested = root.child("level", AuroraStrings.TextFields).child("level", AuroraStrings.PlainGroup)
        val first = base.copy(group = root).register("one")
        val second = base.copy(group = nested).register("two")
        val entries = listOf(first, second)
        validateCatalog(entries)
        val branch = catalogItems(entries).single() as CatalogItem.Branch
        assertSame(first, (branch.children.first() as CatalogItem.Leaf).entry)
        val mid = branch.children.last() as CatalogItem.Branch
        assertSame(nested, (mid.children.single() as CatalogItem.Branch).group)
        val duplicate = GalleryGroup(base.section, "example", AuroraStrings.PlainGroup)
        assertFailsWith<IllegalArgumentException> {
            validateCatalog(entries + base.copy(group = duplicate).register("conflict"))
        }
        assertFailsWith<IllegalArgumentException> {
            validateCatalog(listOf(base.copy(section = GallerySection.Design, group = nested).register("wrong")))
        }
    }
}
