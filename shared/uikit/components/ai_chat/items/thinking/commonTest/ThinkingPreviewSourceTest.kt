package ru.aequicor.uikit.components.ai_chat.items

import kotlin.test.*
import ru.aequicor.uikit.chat.ToolContent

class ThinkingPreviewSourceTest {
    @Test fun onlyTextAndMarkdownContributeToTheSubtitle() {
        val parts = listOf(
            ToolContent.Text("first\r\n \n"),
            ToolContent.Console("test", "console"),
            ToolContent.Markdown("**second**"),
            ToolContent.Diff("-old\n+new"),
            ToolContent.Text("\nthird\n\t"),
        )
        assertEquals("first\n**second**", thinkingPreviewSource(parts, tail = false))
        assertEquals("**second**\nthird", thinkingPreviewSource(parts, tail = true))
        assertEquals("", thinkingPreviewSource(listOf(ToolContent.Text(" \r\n\t ")), tail = true))
    }

    @Test fun aHugeResultCanBeReadFromEitherEdge() {
        val large = listOf(ToolContent.Text("a\nb\n" + "skip\n".repeat(100_000) + "c\nd"))
        assertEquals("a\nb", thinkingPreviewSource(large, tail = false))
        assertEquals("c\nd", thinkingPreviewSource(large, tail = true))
    }

    @Test fun aSingleLongParagraphIsBoundedAndSurrogatePairsStayIntact() {
        val prefix = "a".repeat(PreviewWindow - 1)
        val suffix = "b".repeat(PreviewWindow - 1)
        val blocks = listOf(ToolContent.Text(prefix + "📄" + "middle".repeat(100_000) + "📄" + suffix))
        assertEquals(prefix + "📄", thinkingPreviewSource(blocks, tail = false))
        assertEquals(suffix, thinkingPreviewSource(blocks, tail = true))
    }
}
