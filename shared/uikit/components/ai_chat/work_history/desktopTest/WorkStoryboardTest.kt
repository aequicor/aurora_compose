@file:OptIn(androidx.compose.ui.test.ExperimentalTestApi::class)

package ru.aequicor.chat

import androidx.compose.ui.test.*
import androidx.compose.ui.test.v2.runDesktopComposeUiTest
import kotlin.test.*
import ru.aequicor.uikit.gallery.GalleryCatalog
import ru.aequicor.uikit.gallery.WorkbenchScreen
import ru.aequicor.uikit.theme.AuroraTheme
import ru.aequicor.uikit.theme.ThemeMode

class WorkStoryboardTest {
    @Test fun seekingMovesThePreviewAndKeepsTheChosenStateOnReturn() {
        for (id in listOf("thinking", "work-history", "work-step")) for (mode in ThemeMode.entries) {
            runDesktopComposeUiTest(1280, 960) {
                setContent {
                    AuroraTheme(mode) { WorkbenchScreen(GalleryCatalog.requireById(id), {}, compact = false) }
                }
                val target = when (id) {
                    "thinking" -> hasTestTag("tool-preview-thinking") or hasTestTag("tool-output-thinking")
                    "work-step" -> hasTestTag("work-step-demo")
                    else -> hasTestTag("work-history-view")
                }
                fun height(container: String) = onNode(
                    target and hasAnyAncestor(hasTestTag(container))
                ).fetchSemanticsNode().size.height
                val live = height("live-preview")
                onNodeWithTag("storyboard-expand").performScrollTo().performClick()
                val key = when (id) {
                    "thinking" -> 22
                    "work-step" -> 24
                    else -> 16
                }
                fun seek(i: Int): Int {
                    onNodeWithTag("motion-key-$i").performScrollTo().performClick()
                    waitForIdle()
                    return height("storyboard-panel")
                }
                val closed = seek(0)
                val open = seek(key)
                assertTrue(open > closed, "$id $mode $closed -> $open")
                onNodeWithTag("preview-state").assertTextEquals("Развёрнуто")
                chatCapture("storyboard-$id-$mode")
                assertEquals(closed, seek(0))
                onNodeWithTag("storyboard-close").performClick()
                onNodeWithTag("preview-state").assertTextEquals("Свёрнуто")
                assertEquals(closed, height("live-preview"))
                onNodeWithTag("preview-reset").performScrollTo().performClick()
                assertEquals(live, height("live-preview"))
            }
        }
    }
}
