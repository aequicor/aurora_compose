package ru.aequicor.uikit.chat

import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.TextStyle
import kotlin.test.*
import ru.aequicor.uikit.primitives.markdown.*
import ru.aequicor.uikit.tokens.auroraLightColors

class MarkdownDocumentTest {
    private val ink = MarkdownInk(auroraLightColors(), TextStyle.Default, TextStyle.Default)

    @Test fun displayHasLiveStylingAndRevealsJustTheCurrentSpan() {
        val source = "**первый** и **второй**\n[x](https://example.org) и `код`"
        val doc = parseDocument(source)
        assertEquals("первый и второй\nx и код", MarkdownProjection(doc, ink).rendered.text)
        val edit = MarkdownProjection(doc, ink, TextRange(5))
        assertEquals("**первый** и второй\nx и код", edit.rendered.text)
        assertEquals(5, edit.transformedToOriginal(5))
        assertTrue(edit.rendered.spanStyles.isNotEmpty())
    }

    @Test fun partialSelectionsRoundTripNestedMarkupAndLinks() {
        val source = "**One *two* three** [site](https://example.org) and ``a`b``"
        val formatted = MarkdownProjection(parseDocument(source), ink).rendered
        assertEquals("One two three site and a`b", formatted.text)
        assertEquals(source, formatted.selectedMarkdown())
        assertEquals("**ne *tw***", formatted.subSequence(1, 6).selectedMarkdown())
        assertEquals("***two***", formatted.subSequence(4, 7).selectedMarkdown())
        assertEquals("**ree** [si](https://example.org)", formatted.subSequence(10, 16).selectedMarkdown())
        assertEquals("", formatted.subSequence(5, 5).selectedMarkdown())
    }

    @Test fun selectedBlocksAndListMarkersUseTheirExactSource() {
        val source = "- [x] done\n- todo\n\n```kt\nval item = 2\n```\nend"
        val document = parseDocument(source)
        val block = document.blocks.single()
        val value = MarkdownProjection(document, ink, embedded = mapOf(block to androidx.compose.ui.unit.TextUnit.Unspecified))
        assertEquals(source, value.rendered.selectedMarkdown())
    }

    @Test fun tablesAndFencesAreIndependentOfQuoteHeights() {
        val doc = parseDocument("**a**\n$QuoteMarker\n| A | B |\n| --- | --- |\n| 1 | 2 |\n\n```mermaid\ngraph TD\n```\n\n```kt\nval a = 1\n```",
            listOf(MessageReference("i", "abc")))
        assertEquals(listOf(BlockKind.Reference, BlockKind.Table, BlockKind.Diagram, BlockKind.Code),
            doc.blocks.map { it.kind })
        assertEquals("graph TD", doc.blocks[2].content)
        assertEquals("val a = 1", doc.blocks.last().content)
        assertEquals(listOf(listOf("A", "B"), listOf("1", "2")), tableRows(doc.blocks[1].content))
    }

    @Test fun nestedMarkupAndUnicodeKeepMonotonicBoundaryMappings() {
        val doc = parseDocument("## **one *two* три**\r\n\r\n- ~~old~~ 😀\n[сайт](https://example.org)")
        for (i in 0..doc.source.length) {
            val map = MarkdownProjection(doc, ink, TextRange(i))
            val raw = (0..doc.source.length).map(map::originalToTransformed)
            val view = (0..map.rendered.length).map(map::transformedToOriginal)
            assertEquals(raw.sorted(), raw)
            assertEquals(view.sorted(), view)
            assertEquals(map.rendered.length, raw.last())
            assertEquals(doc.source.length, view.last())
        }
    }

    @Test fun softBreakContinuesListsAndTerminatesEmptyOnes() {
        assertEquals("9. item\n10. ", ChatDraft("9. item").newLine().text)
        assertEquals("- [x] ok\n- [ ] ", ChatDraft("- [x] ok").newLine().text)
        assertEquals("one\n", ChatDraft("one\n- ").newLine().text)
    }
}
