package ru.aequicor.uikit.chat

import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.unit.sp
import kotlin.test.*
import ru.aequicor.uikit.primitives.markdown.*
import ru.aequicor.uikit.tokens.auroraLightColors

class QuoteDraftTest {
    private val first = MessageReference("first", "**quoted**", target = MessageTarget(range = TextRange(2, 8)))
    private val second = MessageReference("second", "line 1\nline 2")

    @Test fun insertionStopsAtTheCardEdgeAndKeepsBothTextRuns() {
        val draft = ChatDraft("leftRIGHT", selection = TextRange(4)).quote(first)
        assertEquals("left\n$QuoteMarker\nRIGHT", draft.text)
        assertEquals(TextRange(6), draft.selection)
        assertEquals("left\n$QuoteMarker\ntyped\nRIGHT", draft.replace(draft.selection, "typed").text)
        assertEquals("left\ntyped\n$QuoteMarker\nRIGHT", draft.replace(TextRange(5), "typed").text)
        val both = draft.quote(second)
        assertEquals("left\n$QuoteMarker\n$QuoteMarker\nRIGHT", both.text)
        assertEquals(TextRange(8), both.selection)
        assertEquals("> **quoted**\n> line 1\n> line 2", both.selectedMarkdown(TextRange(8, 5)))
        assertEquals("left\nRIGHT", both.replace(TextRange(8, 5), "").text)
    }

    @Test fun composingTextStaysOnTheTypedSideOfTheInsertedSeparator() {
        val quote = ChatDraft().quote(first)
        val after = quote.editField(TextFieldValue("${QuoteMarker}か", TextRange(2), TextRange(1, 2)))
        assertEquals("$QuoteMarker\nか", after.draft.text)
        assertEquals(TextRange(3), after.draft.selection)
        assertEquals(TextRange(2, 3), after.composition)
        val commit = after.draft.editField(TextFieldValue("$QuoteMarker\n漢字", TextRange(4)))
        assertNull(commit.composition)
        assertEquals(listOf(first), commit.draft.quotes)
        assertEquals("$QuoteMarker\n漢字", commit.draft.text)

        val before = quote.copy(selection = TextRange(0))
            .editField(TextFieldValue("한$QuoteMarker", TextRange(1), TextRange(0, 1)))
        assertEquals("한\n$QuoteMarker", before.draft.text)
        assertEquals(TextRange(1), before.draft.selection)
        assertEquals(TextRange(0, 1), before.composition)
        assertEquals(listOf(first), before.draft.quotes)
    }

    @Test fun explicitLineBreaksMakeOneEditableRowOnTheChosenSide() {
        val quote = ChatDraft().quote(first)
        for (separator in listOf("\n", "\r", "\r\n")) {
            val before = quote.replace(TextRange(0), separator)
            assertEquals("${separator}$QuoteMarker", before.text)
            assertEquals(TextRange(0), before.selection)
            val after = quote.replace(TextRange(1), separator)
            assertEquals("$QuoteMarker$separator", after.text)
            assertEquals(TextRange(after.text.length), after.selection)
            assertEquals(quote, after.replace(TextRange(1, after.text.length), ""))
            val body = "A$separator$separator$QuoteMarker${separator}B"
            val i = body.indexOf(QuoteMarker)
            val draft = ChatDraft(body, listOf(first), selection = TextRange(i + 1))
            assertEquals("A$separator${separator}B", draft.replace(TextRange(i + 1, i), "").text)
        }
    }

    @Test fun repeatedObjectsFollowTheActualEditWithAStaleOrReversedSelection() {
        val quotes = listOf(first, second)
        val row = "$QuoteMarker\n$QuoteMarker"
        val kept = TextFieldValue(QuoteMarker.toString(), TextRange(1))
        val draft = ChatDraft(row, quotes, selection = TextRange(3, 1))
        assertEquals(listOf(first), draft.edit(kept).quotes)
        assertEquals(listOf(second), draft.copy(selection = TextRange(0, 2)).edit(kept).quotes)
        val stale = ChatDraft("A\n$row\nZ", quotes, selection = TextRange(0))
        val next = stale.edit(TextFieldValue("A\n$row\nend", TextRange(9)))
        assertEquals(quotes, next.quotes)
        assertEquals("A\n$row\nend", next.text)
        assertEquals("A\n$row\nend\uFFFD", next.replace(next.selection, QuoteMarker.toString()).text)
    }

    @Test fun expandedMarkersHaveTwoStopsAndNoParagraphBetweenConsecutiveCards() {
        val source = "**A**\r\n$QuoteMarker\r\n$QuoteMarker\nB"
        val doc = parseDocument(source, listOf(first, second))
        val marker = "\u00a0".repeat(12)
        val projection = MarkdownProjection(doc, MarkdownInk(auroraLightColors(), TextStyle.Default, TextStyle.Default),
            TextRange(source.length), doc.blocks.associateWith { 54.sp }, marker)
        val paragraphs = projection.rendered.paragraphStyles
        assertEquals(2, paragraphs.size)
        assertEquals(paragraphs.first().end, paragraphs.last().start)
        for (block in doc.blocks) {
            val start = projection.originalToTransformed(block.range.min)
            val end = projection.originalToTransformed(block.range.max)
            assertEquals(marker, projection.rendered.text.substring(start, end))
            for (i in start..end) {
                val edge = if (i - start <= marker.length / 2) block.range.min else block.range.max
                assertEquals(edge, projection.transformedToOriginal(i))
            }
        }
        val display = (0..source.length).map(projection::originalToTransformed)
        val raw = (0..projection.rendered.length).map(projection::transformedToOriginal)
        assertEquals(display.sorted(), display)
        assertEquals(raw.sorted(), raw)
        assertEquals(source.length, raw.last())
    }
}
