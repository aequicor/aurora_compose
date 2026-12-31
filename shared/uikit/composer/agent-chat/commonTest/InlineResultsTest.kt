package ru.aequicor.uikit.chat

import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.unit.sp
import ru.aequicor.uikit.primitives.markdown.selectedMarkdown
import ru.aequicor.uikit.primitives.markdown.MarkdownInk
import ru.aequicor.uikit.primitives.markdown.MarkdownProjection
import ru.aequicor.uikit.tokens.auroraLightColors
import kotlin.test.*

class InlineResultsTest {
    private val report = ChatFile(
        "report", "report.html", "text/html",
        displayInline = true, htmlSourceUri = "file:///result/monthly report.html",
    )
    private val second = report.copy(id = "second", htmlSourceUri = """D:\data\second.html""")
    private val ink = MarkdownInk(auroraLightColors(), TextStyle.Default, TextStyle.Default)

    @Test
    fun aStandaloneLinkIsReplacedAndTheOriginalDocumentRemainsIntact() {
        val raw = "До\n\n[Открыть](./monthly%20report.html)\n\nПосле"
        val result = parseDocument(raw).withInlineResults(listOf(report, second))
        val embed = result.previews.keys.single()
        assertEquals("[Открыть](./monthly%20report.html)", raw.substring(embed.range.min, embed.range.max))
        assertEquals(listOf(report), result.previews[embed])
        assertEquals(listOf(second), result.trailing)
        assertEquals(raw, result.document.source)
        val view = MarkdownProjection(result.document, ink, embedded = mapOf(embed to 65.sp))
        assertFalse("Открыть" in view.rendered.text)
        assertEquals(raw, view.rendered.selectedMarkdown())
        assertTrue(messageLinks(result.document, view).isEmpty())
        val offset = raw.indexOf("После")
        assertEquals(offset, view.transformedToOriginal(view.originalToTransformed(offset)))
    }

    @Test
    fun proseKeepsLinksAndARepeatedTargetRendersJustOnceInReadingOrder() {
        val body = "Первый [два](second.html),\nзатем [один](monthly%20report.html).\n\n[ещё](second.html)"
        val result = parseDocument(body).withInlineResults(listOf(report, second))
        val embed = result.previews.keys.single()
        assertEquals(listOf(second, report), result.previews.getValue(embed))
        assertEquals(body.indexOf("\n\n"), embed.range.min)
        assertEquals("\n", body.substring(embed.range.min, embed.range.max))
        assertTrue(result.trailing.isEmpty())
        val view = MarkdownProjection(result.document, ink, embedded = mapOf(embed to 100.sp))
        assertEquals(listOf("два", "один", "ещё"), messageLinks(result.document, view).map { it.label })
    }

    @Test
    fun matchingRequiresAnUnambiguousAuthorizedArtifactAndAClosedMarkdownLink() {
        val other = report.copy(id = "other", htmlSourceUri = "/other/monthly report.html")
        for (raw in listOf(
            "[Открыть](monthly%20report.html)", "[не готово](monthly%20report.html",
            "[не совпадает](/monthly%20report.html)", "`[код](/result/monthly%20report.html)`",
            "```text\n[код](/result/monthly%20report.html)\n```", "monthly report.html",
        )) {
            val result = parseDocument(raw).withInlineResults(listOf(report, other))
            assertTrue(result.previews.isEmpty(), raw)
            assertEquals(listOf(report, other), result.trailing, raw)
        }
        val full = parseDocument("[Точный](/result/monthly%20report.html)")
        assertEquals(listOf(report), full.withInlineResults(listOf(report, other)).previews.values.single())
        assertTrue(full.withInlineResults(listOf(report.copy(displayInline = false))).previews.isEmpty())
        assertTrue(full.withInlineResults(listOf(report.copy(htmlSourceUri = null))).previews.isEmpty())
        assertTrue(full.withInlineResults(listOf(report.copy(name = "r.txt", mime = "text/plain"))).previews.isEmpty())
    }

    @Test
    fun eachStreamingPrefixOwnsExactlyOneInstanceOfEachFile() {
        val text = "Отчёт [два](second.html)\r\n\r\nГотово"
        for (end in 0..text.length) {
            val prefix = text.take(end)
            val result = parseDocument(prefix).withInlineResults(listOf(report, second))
            assertEquals(listOf("report", "second"), (result.previews.values.flatten() + result.trailing).map { it.id }.sorted())
            if (')' !in prefix) assertTrue(result.previews.isEmpty())
        }
        val result = parseDocument(text).withInlineResults(listOf(report, second))
        val key = result.previews.keys.singleOrNull() ?: fail("Paragraphs: ${result.document.decorations}")
        assertEquals("\r\n", text.substring(key.range.min, key.range.max))
    }
}
