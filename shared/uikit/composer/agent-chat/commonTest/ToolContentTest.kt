package ru.aequicor.uikit.chat

import kotlin.test.*

class ToolContentTest {
    @Test fun acpCategoriesDoNotImplyTheOutputFormat() {
        val expected = "read edit delete move search execute think fetch switch_mode other".split(" ")
        assertEquals(expected, ToolKind.entries.map { it.acp })
        assertEquals(ToolKind.entries, expected.map(ToolKind::fromAcp))
        assertEquals(ToolKind.Other, ToolKind.fromAcp("unknown"))
        assertEquals(ToolKind.Other, ToolKind.fromAcp(null))
        val blocks = listOf(ToolContent.Markdown("begin"), ToolContent.Console("check"), ToolContent.Markdown("end"))
        for (kind in ToolKind.entries) {
            val event = ToolEvent("id", "title", WorkStatus.Running, kind, blocks)
            assertEquals(blocks, event.copy(status = WorkStatus.Completed).content)
            assertTrue(event.hasOutput)
            assertTrue(blocks.none { it.indexed })
        }
    }

    @Test fun fragmentsPreserveLineBreaksAndSurrogatePairs() {
        val rows = List(500) { "value $it" }
        for (separator in listOf("\n", "\r\n")) {
            val text = rows.joinToString(separator)
            val slices = ToolContent.Text(text).slices
            assertTrue(slices.size > 1)
            assertEquals(text, (0 until slices.size).joinToString(separator, transform = slices::text))
            for (i in 0 until slices.size) assertEquals(i, slices.indexAt(slices.offset(i)))
        }
        val long = "a".repeat(4095) + "🌐" + "b".repeat(40_000)
        val pieces = ToolContent.Code(long).slices
        val contents = List(pieces.size, pieces::text)
        assertTrue(contents.none { it.first().isLowSurrogate() || it.last().isHighSurrogate() })
        assertEquals(long, contents.joinToString(""))
    }

    @Test fun appendDoesNotChangeOldRevisionsOrDuplicateAnIncompleteLine() {
        val console = ToolContent.Console("gradle check", "one\n".repeat(100_000) + "par")
        assertFalse(console.indexed)
        val slices = console.slices
        val updated = console.appendOutput("tial\nend")
        assertTrue(console.output.endsWith("par"))
        assertEquals(slices.offset(3000), updated.slices.offset(3000))
        assertTrue(updated.slices.text(updated.slices.size - 1).endsWith("partial\nend"))
        val replaced = updated.copy(output = "different")
        assertEquals(1, replaced.slices.size)
        assertEquals("different", replaced.slices.text(0))
    }

    @Test fun fencedCodeKeepsItsLanguageAcrossSlices() {
        val marker = "~".repeat(3)
        val text = "${marker}kotlin\n" + "val x = 1\n".repeat(300) + marker
        val slices = ToolContent.Markdown(text).slices
        assertTrue(slices.size > 2)
        for (index in 0 until slices.size) {
            assertTrue(slices.text(index).startsWith("${marker}kotlin"))
            assertTrue(slices.text(index).endsWith(marker))
        }
    }
}
