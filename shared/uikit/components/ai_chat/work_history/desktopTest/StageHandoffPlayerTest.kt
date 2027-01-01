@file:OptIn(androidx.compose.ui.test.ExperimentalTestApi::class)
package ru.aequicor.chat

import androidx.compose.ui.input.key.Key
import androidx.compose.ui.test.*
import androidx.compose.ui.test.v2.runDesktopComposeUiTest
import kotlin.test.*
import ru.aequicor.uikit.gallery.GalleryCatalog
import ru.aequicor.uikit.gallery.WorkbenchScreen
import ru.aequicor.uikit.theme.AuroraTheme
import ru.aequicor.uikit.theme.ThemeMode

class StageHandoffPlayerTest {
    @Test fun chat() = inspect("agent-chat")
    @Test fun history() = inspect("work-history")

    private fun inspect(id: String) {
        for (mode in ThemeMode.entries) runDesktopComposeUiTest(1280, 960) {
            setContent {
                AuroraTheme(mode) { WorkbenchScreen(GalleryCatalog.requireById(id), {}, compact = false) }
            }
            onNodeWithTag("storyboard-expand").performScrollTo().performClick()
            onNodeWithTag("scenario-stage-handoff").performScrollTo().performClick().assertIsSelected()
            waitUntil(timeoutMillis = 20_000) { onAllNodesWithTag("motion-key-39").fetchSemanticsNodes().isNotEmpty() }
            fun row(tag: String) = onNode(hasTestTag(tag) and hasAnyAncestor(hasTestTag("storyboard-panel")),
                useUnmergedTree = true)
            fun seek(index: Int) {
                onNodeWithTag("motion-key-$index").performScrollTo().performClick().assertIsSelected()
                waitForIdle()
            }
            val first = row("tool-layout")
            val second = row("tool-themes")
            val dots = row("request-dots")
            fun top() = first.assertIsDisplayed().fetchSemanticsNode().boundsInRoot.top
            seek(0)
            dots.assertIsDisplayed()
            second.assertDoesNotExist()
            val start = top()
            seek(15)
            val middle = top()
            chatCapture("stage-$id-$mode-middle")
            seek(39)
            val end = top()
            second.assertIsDisplayed()
            row("step-layout").assertDoesNotExist()
            row("step-themes").assertIsDisplayed()
            dots.assertIsDisplayed()
            assertTrue(start > middle && middle > end, "$id $mode $start > $middle > $end")
            chatCapture("stage-$id-$mode-final")
            seek(15)
            assertEquals(middle, top())
            seek(0)
            assertEquals(start, top())
            onNodeWithTag("motion-property-markerFill").performClick().assertIsSelected()
            onNodeWithTag("motion-curve").requestFocus().performKeyInput { pressKey(Key.DirectionRight) }
            onNodeWithTag("motion-previous").performClick()
            onNodeWithTag("motion-key-0").assertIsSelected()
            mainClock.autoAdvance = false
            onNodeWithTag("motion-play").performClick()
            mainClock.advanceTimeBy(750)
            onNodeWithTag("motion-play").performClick()
            mainClock.advanceTimeBy(64)
            val paused = top()
            mainClock.advanceTimeBy(500)
            assertEquals(paused, top())
            onNodeWithTag("motion-play").performClick()
            mainClock.advanceTimeBy(3000)
            mainClock.autoAdvance = true
            assertEquals(end, top())
            second.assertIsDisplayed()
        }
    }
}
