package ru.aequicor.uikit.components.ai_chat

import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import kotlin.test.*
import ru.aequicor.uikit.primitives.markdown.MarkdownInk
import ru.aequicor.uikit.tokens.*

class StreamingMarkdownTest {
    private val ink = MarkdownInk(auroraLightColors(), TextStyle.Default, TextStyle.Default)
    private fun running(raw: String) = streamMarkup(streamingMarkdownPreview(raw), ink) {}

    @Test fun fragmentsCanEndInsideMarkup() {
        for (raw in listOf("**Отч", "**Отчёт*", "**Отчёт**")) {
            val value = running(raw)
            assertEquals(raw.trim('*'), value.text, raw)
            assertTrue(value.spanStyles.any { it.item.fontWeight == FontWeight.SemiBold })
        }
        val rich = running("Один *два* и ~~три~~, затем `four")
        assertEquals("Один два и три, затем four", rich.text)
        assertTrue(rich.spanStyles.any { it.item.fontStyle == FontStyle.Italic })
        assertTrue(rich.spanStyles.any { it.item.textDecoration == TextDecoration.LineThrough })
        assertTrue(rich.spanStyles.any { it.item.fontFamily != null })
        assertEquals("name_here", running("name_here").text)
        assertEquals("2 * 3", running("2 * 3").text)
    }

    @Test fun partialLinksNeverDispatchAndCompletedLinksKeepTheOriginalAddress() {
        val partial = running("См. [отчёт](project:rep")
        assertEquals("См. отчёт", partial.text)
        assertTrue(partial.getLinkAnnotations(0,partial.length).isEmpty())
        val ready = running("См. [отчёт](project:report.md)")
        val link = ready.getLinkAnnotations(0,ready.length).single()
        assertEquals("отчёт", ready.text.substring(link.start,link.end))
        assertEquals("project:report.md", (link.item as androidx.compose.ui.text.LinkAnnotation.Clickable).tag)
    }

    @Test fun incompleteDestinationsWithInnerParenthesesDoNotLeakIntoTheLabel() {
        for (address in listOf("https://example.org/(part)", "file:a\\)b", "<file:a)b>")) {
            val partial = "Документ [текст]($address"
            assertEquals("Документ текст", streamingMarkdownPreview(partial))
            assertEquals("$partial)", streamingMarkdownPreview("$partial)"))
            assertTrue(running(partial).getLinkAnnotations(0, "Документ текст".length).isEmpty())
        }
        assertEquals("``x ` y``", streamingMarkdownPreview("``x ` y"))
        assertEquals("``x ` y``", streamingMarkdownPreview("``x ` y`"))
    }

    @Test fun tableLinksKeepTheirActionAndRangeAfterSplittingRows() {
        val source = "| Name | Status |\n| --- | --- |\n| [Log](file:log) | OK |"
        val row = running(source).streamRows().last()
        val link = row.getLinkAnnotations(0, row.length).single()
        assertEquals("Log", row.text.substring(link.start, link.end))
        assertEquals("file:log", (link.item as androidx.compose.ui.text.LinkAnnotation.Clickable).tag)
        val plain = streamMarkup(source, ink, null)
        assertTrue(plain.getLinkAnnotations(0, plain.length).isEmpty())
    }

    @Test fun codeFencesAndColoredPatchesSurviveProgressiveParsing() {
        val src = "```diff\n- return old\n+ return **new**"
        for (prefix in src.indices) {
            val raw = src.take(prefix)
            running(raw)
            assertEquals(src.substring(0,prefix),raw)
        }
        val colors = auroraMonochromeDarkColors()
        val result = streamMarkup(src + "\n```", ink.copy(colors = colors), null)
        assertEquals("- return old\n+ return **new**", result.text)
        val lines = result.streamRows()
        assertTrue(lines[0].spanStyles.any { it.item.color == colors.diffRemoved })
        assertTrue(lines[1].spanStyles.any { it.item.color == colors.diffAdded })
        assertEquals("val raw = `test", running("```kt\nval raw = `test").text)
    }

    @Test fun rowsKeepClippedStylesAndTheStreamIsNotSplitOnSoftWraps() {
        val source = "A\n**B**\n\n- text\n\n| One | Two |\n|---|---|\n| A | B |"
        val rows = running(source).streamRows()
        assertEquals(listOf("A","B","• text","One  │  Two","A  │  B"), rows.map(AnnotatedString::text))
        assertTrue(rows[1].spanStyles.any { it.item.fontWeight == FontWeight.SemiBold && it.start==0 && it.end==1 })
        assertTrue(AnnotatedString("").streamRows().isEmpty())
        assertEquals(listOf("A", "B"), AnnotatedString("A\r\nB\n").streamRows().map { it.text })
    }
}
