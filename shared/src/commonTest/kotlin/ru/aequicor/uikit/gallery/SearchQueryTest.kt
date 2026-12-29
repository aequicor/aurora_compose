package ru.aequicor.uikit.gallery

import kotlin.test.*
import ru.aequicor.uikit.primitives.SearchIndex
import ru.aequicor.uikit.primitives.SearchTerms
import ru.aequicor.uikit.tokens.GalleryLanguage

class SearchQueryTest {
    private val catalog = GalleryCatalog

    @Test
    fun correctsOneEditPerWordIncludingAdjacentSwaps() {
        val button = GalleryCatalog.requireById("button")
        for (query in listOf("buton", "buttton", "butyon", "butotn", "кнпока", "кнопкв", "кнопкаа",
            "кнока", "кнпока primray", "AuroraButon")) {
            assertTrue(button in catalog.search(query), query)
        }
        assertTrue(GalleryCatalog.requireById("motion-dropdown-menu") in catalog.search("animtion drpodown"))
        assertTrue(GalleryCatalog.requireById("badge").matches("счётчки"))
        assertTrue(GalleryCatalog.requireById("dropdown-menu").matches("seleccionn", GalleryLanguage.Spanish))
    }

    @Test
    fun switchesPhysicalKeysPerWordIncludingPunctuationAndTypos() {
        val button = GalleryCatalog.requireById("button")
        for (query in listOf("RYJGRF", "игеещт", "primary ryjgrf", "игещт", "rygjrf", "игеещт кнопка")) {
            assertTrue(button in catalog.search(query), query)
        }
        assertTrue(GalleryCatalog.requireById("plain-text-field") in catalog.search(",tp hfvrb"))
        assertTrue(GalleryCatalog.requireById("badge") in catalog.search(",tql; cx`nxbr"))
        assertTrue(GalleryCatalog.requireById("badge") in catalog.search("<TQL:"))
        assertTrue(button.matches("игеещт", GalleryLanguage.English))
        assertFalse(button.matches("ryjgrf", GalleryLanguage.English))
        assertTrue(SearchTerms(GalleryLanguage.French, "example").matches("exq,ple"))
        assertTrue(SearchTerms(GalleryLanguage.German, "typography").matches("tzpographz"))
    }

    @Test
    fun preciseMatchesWinAndUnrelatedWordsStayOut() {
        val items = listOf("mail", "main", "mall", "small")
        val index = SearchIndex(items, GalleryLanguage.Russian) { name, language -> SearchTerms(language, name) }
        assertEquals(items, index.search("  "))
        assertEquals(listOf("mail"), index.search("mail"))
        assertEquals(listOf("mail"), index.search("ьфшд"))
        assertEquals(listOf("mail"), index.search("mial"))
        assertEquals(listOf("mail", "main"), index.search("mai"))
        assertTrue(index.search("mil").isEmpty())
        assertTrue(index.search("mxyl").isEmpty())
        assertTrue(catalog.search("button qzxw").isEmpty())
        assertEquals(listOf("underlined-text-area"), catalog.search("underlined textarea").map { it.id })
        assertEquals(GalleryCatalog.components, catalog.search(""))
    }

    @Test
    fun skillInstructionsKeepPhraseOrderWithCorrections() {
        val skill = SearchTerms(GalleryLanguage.Russian, "skills/guide", instructions = "First: проверь кнопку. AuroraTextInput")
        assertTrue(skill.matches("проверь кнпоку"))
        assertTrue(skill.matches("проверь ryjgre"))
        assertTrue(skill.matches("AuroraTextInpt"))
        assertFalse(skill.matches("кнопку проверь"))
    }
}
