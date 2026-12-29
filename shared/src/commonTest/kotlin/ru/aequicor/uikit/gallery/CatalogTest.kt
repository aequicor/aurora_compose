package ru.aequicor.uikit.gallery

import kotlin.test.*
import ru.aequicor.uikit.gallery.motion.Recording

class CatalogTest {
    private val pages = GalleryCatalog.components

    @Test
    fun completeAndDiscoverable() {
        validateCatalog(pages)
        assertEquals(GallerySection.entries, pages.map { it.section }.distinct())
        assertEquals(pages, GallerySection.entries.flatMap { GalleryCatalog.bySection(it) })
        val originalIds = listOf("todo-list", "button", "card", "badge", "dropdown-menu", "colors", "typography",
            "spacing", "shapes", "motion", "icons", "templates", "illustrations", initialComponentId)
        originalIds.forEach { assertNotNull(GalleryCatalog.find(it), it) }
        for (style in listOf("material", "plain", "outlined")) {
            for (suffix in listOf("field", "area")) {
                val entry = GalleryCatalog.requireById("$style-text-$suffix")
                assertNotNull(entry.page.spec?.input)
                assertTrue(entry.matches("ввод"))
                assertTrue(entry.matches("text$suffix"))
            }
        }
        assertTrue(GalleryCatalog.requireById("dropdown-menu").matches("выпадающее"))
        assertTrue(GalleryCatalog.requireById("dropdown-menu").matches("dropDOWN Menu"))
        assertNull(GalleryCatalog.find("missing"))
    }

    @Test
    fun brokenEntriesAreRejected() {
        val menu = GalleryCatalog.requireById("dropdown-menu")
        assertFailsWith<IllegalArgumentException> { validateCatalog(pages + menu) }
        for (broken in listOf(menu.page.copy(spec = null), menu.page.copy(related = listOf("missing")),
            menu.page.copy(spec = menu.page.spec!!.copy(keyboard = null)),
            menu.page.copy(spec = menu.page.spec!!.copy(tokens = emptyList())))) {
            assertFailsWith<IllegalArgumentException> { validateCatalog(pages - menu + broken.register(menu.id)) }
        }
    }

    @Test
    fun playbackUsesMeasuredTimes() {
        val data = "200\t40\t2\t5\t0\t2\n0\tscale=1\n32\tscale=0.97\n48\tscale=0.98"
        val r = Recording.parse(data)
        assertEquals(400, r.pixels.width)
        assertEquals(80, r.pixels.height)
        assertEquals(800, r.offset(2).x)
        assertEquals(listOf(0, 2), r.keyframes)
        assertFails { Recording.parse(data.replaceFirst("5\t0\t2", "5\t0\t3")) }
        assertEquals(1, r.nearest(28f))
        assertEquals(2, r.nearest(47f))
        assertFails { Recording.parse(data.replace("48", "32")) }
        assertFails { Recording.parse(data.replace("0.97", "NaN")) }
    }
}
