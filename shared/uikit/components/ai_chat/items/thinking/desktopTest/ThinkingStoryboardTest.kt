@file:OptIn(androidx.compose.ui.test.ExperimentalTestApi::class)

package ru.aequicor.chat

import androidx.compose.ui.graphics.toPixelMap
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.test.*
import androidx.compose.ui.test.v2.runDesktopComposeUiTest
import kotlin.math.abs
import kotlin.test.*
import ru.aequicor.uikit.gallery.GalleryCatalog
import ru.aequicor.uikit.gallery.WorkbenchScreen
import ru.aequicor.uikit.theme.AuroraTheme
import ru.aequicor.uikit.theme.ThemeMode

class ThinkingStoryboardTest {
    @Test fun completionCanBeInspectedInBothDirections() = inspect("thinking")

    @Test fun completionKeepsTheStageAndItsOtherEventsStill() = inspect("work-history")

    private fun inspect(id: String) {
        val inHistory = id == "work-history"
        val capture = if (inHistory) "history-thinking-story" else "thinking-story"
        for (theme in ThemeMode.entries) runDesktopComposeUiTest(1280, 960) {
            setContent {
                AuroraTheme(theme) {
                    WorkbenchScreen(GalleryCatalog.requireById(id), {}, compact = false)
                }
            }
            onNodeWithTag("storyboard-expand").performScrollTo().performClick()
            val completion = onNodeWithTag("scenario-thinking-completion")
            completion.performScrollTo().performClick().assertIsSelected()
            waitUntil(timeoutMillis = 15_000) { onAllNodesWithTag("motion-key-24").fetchSemanticsNodes().isNotEmpty() }
            fun inPanel(tag: String) = onNode(hasTestTag(tag) and hasAnyAncestor(hasTestTag("storyboard-panel")))
            val preview = inPanel("tool-preview-thinking")
            val fixed = if (inHistory) listOf("toggle-work-history", "step-read", "tool-read", "tool-thinking", "tool-edit")
                .associateWith { inPanel(it).assertIsDisplayed().fetchSemanticsNode().boundsInRoot }
                else emptyMap()
            val bounds = preview.assertIsDisplayed().fetchSemanticsNode().boundsInRoot
            fun pixels(): List<Float> {
                waitForIdle()
                assertEquals(bounds, preview.fetchSemanticsNode().boundsInRoot)
                for ((tag, rect) in fixed) assertEquals(rect, inPanel(tag).fetchSemanticsNode().boundsInRoot, tag)
                val bitmap = preview.captureToImage().toPixelMap()
                return buildList {
                    for (y in 0 until bitmap.height) for (x in 40 until bitmap.width) add(bitmap[x,y].red)
                }
            }
            fun seek(frame: Int): List<Float> {
                onNodeWithTag("motion-key-$frame").performScrollTo().performClick().assertIsSelected()
                return pixels()
            }
            fun difference(a: List<Float>, b: List<Float>) =
                a.indices.sumOf { abs(a[it] - b[it]).toDouble() }

            val tail = pixels()
            assertEquals(tail, seek(0))
            chatCapture("$capture-$theme-tail")
            val faded = seek(6)
            val words = seek(13)
            chatCapture("$capture-$theme-words")
            val head = seek(24)
            chatCapture("$capture-$theme-head")
            assertTrue(difference(tail, head) > 20, "The last lines must differ from the first")
            assertTrue(difference(tail, faded) > 20)
            assertTrue(difference(head, words) > 20)
            assertEquals(words, seek(13))
            assertEquals(tail, seek(0))
            onNodeWithTag("motion-property-headReveal").performClick().assertIsSelected()
            val curve = onNodeWithTag("motion-curve")
            curve.requestFocus().performKeyInput { pressKey(Key.DirectionRight) }
            onNodeWithTag("motion-previous").performClick()
            onNodeWithTag("motion-key-0").assertIsSelected()
            mainClock.autoAdvance = false
            onNodeWithTag("motion-play").performClick()
            mainClock.advanceTimeBy(550)
            onNodeWithTag("motion-play").performClick()
            val paused = pixels()
            mainClock.advanceTimeBy(600)
            assertEquals(paused, pixels())
            onNodeWithTag("motion-play").performClick()
            mainClock.advanceTimeBy(2000)
            mainClock.autoAdvance = true
            assertEquals(head, pixels())
            onNodeWithTag("scenario-cascade").performClick().assertIsSelected()
            if (inHistory) {
                onNodeWithTag("motion-key-16").performScrollTo().performClick()
                inPanel("tool-plan-thought").assertIsDisplayed()
                inPanel("tool-edit").assertDoesNotExist()
            } else {
                onNodeWithTag("motion-key-22").performScrollTo().performClick()
                onNodeWithTag("tool-output-thinking").assertIsDisplayed()
            }
        }
    }
}
