package ru.aequicor.uikit.chat

import kotlin.test.*

class ToolDiffTest {
    @Test fun replacementSpansStayPairedAcrossLazySlices() {
        val source = " same\r\n".repeat(23) + "-run(before)\r\n+run(after)\r\n+extra()"
        val patch = ToolContent.Diff(source)
        val pieces = (0 until patch.slices.size).map { i ->
            val fragment = patch.slices.text(i)
            patch.changes.lines(fragment, patch.slices.offset(i)).flatMap { line ->
                line.emphasis.map { fragment.substring(it) }
            }
        }
        assertEquals(2, pieces.size)
        assertEquals(listOf("before"), pieces[0])
        assertEquals(listOf("after"), pieces[1])
    }

    @Test fun insertionHighlightsOnlyTheNewArgumentAndDeletionOnlyTheOldOne() {
        val short = "ActiveCapture(session, mode, bounds)"
        val long = "ActiveCapture(session, mode, bounds, captureInjector)"
        for ((old, new) in listOf(short to long, long to short)) {
            val source = "--- a/a.kt\n+++ b/a.kt\n@@ -1 +1 @@\n-$old\n+$new"
            val lines = ToolContent.Diff(source).changes.lines(source, 0)
            val changed = lines.flatMap { it.emphasis }.single()
            assertEquals(", captureInjector", source.substring(changed))
            assertEquals(if (new == long) '+' else '-', lines.single { it.emphasis.isNotEmpty() }.sign)
        }
    }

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
