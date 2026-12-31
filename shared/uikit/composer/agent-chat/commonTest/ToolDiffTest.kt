package ru.aequicor.uikit.chat

import kotlin.test.*

class ToolDiffTest {
    @Test fun countsIgnoreHeadersAndTrackBothLineNumbersAcrossHunks() {
        val raw = "--- a/a.kt\r\n+++ b/a.kt\r\n@@ -18,2 +18,3 @@\n same\n-foo\n+bar\n+baz\n@@ -34 +35 @@\n--- old\n+++ new\n"
        val diff = ToolContent.Diff(raw).changes
        assertEquals(3, diff.added)
        assertEquals(2, diff.removed)
        assertEquals("b/a.kt", diff.file)
        val rows = diff.lines(raw, 0)
        assertEquals(18, rows[3].old)
        assertEquals(18, rows[3].new)
        assertEquals(19, rows[4].old)
        assertNull(rows[4].new)
        assertEquals(20, rows[6].new)
        assertEquals(34, rows[8].old)
        assertEquals(35, rows[9].new)
    }

    @Test fun ratioKeepsBothKindsVisible() {
        for ((text, green) in listOf("" to 0, "+a\n+b\n-c" to 3, "+a" to 5, "-a" to 0,
            ("+a\n".repeat(500) + "-b") to 4, ("-a\n".repeat(500) + "+b") to 1)) {
            assertEquals(green, ToolContent.Diff(text).changes.green)
        }
    }

    @Test fun lazySliceStartsAtTheCorrectHunkLine() {
        val patch = ToolContent.Diff("@@ -1,1000 +1,1000 @@\n" + " line\n".repeat(1000))
        val offset = patch.slices.offset(10)
        val rows = patch.changes.lines(patch.slices.text(10), offset)
        assertEquals(240, rows.first().old)
        assertEquals(240, rows.first().new)
    }

    @Test fun continuationDoesNotCountAsASecondChange() {
        val header = "@@ -1 +1,2 @@\n+"
        val patch = ToolContent.Diff(header.padEnd(4096, 'x') + "+inside\n second")
        assertEquals(1, patch.changes.added)
        val rows = patch.changes.lines(patch.slices.text(1), patch.slices.offset(1))
        assertNull(rows.first().new)
        assertEquals(1, rows.last().old)
        assertEquals(2, rows.last().new)
    }
}
