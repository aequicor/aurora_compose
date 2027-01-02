@file:OptIn(androidx.compose.ui.test.ExperimentalTestApi::class)

package ru.aequicor

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.toPixelMap
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.test.*
import androidx.compose.ui.test.v2.runDesktopComposeUiTest
import kotlin.test.*
import ru.aequicor.uikit.gallery.GalleryCatalog
import ru.aequicor.uikit.gallery.WorkbenchScreen
import ru.aequicor.uikit.theme.*
import ru.aequicor.uikit.tokens.AuroraStrings

class AlertStoryboardTest {
    @Test
    fun seekAndReverseChangeTheActualPreview() {
        for (width in listOf(320, 1280)) runDesktopComposeUiTest(width, 1000) {
            setContent {
                AuroraTheme(if (width == 320) ThemeMode.AuroraDark else ThemeMode.AuroraLight) {
                    Box(Modifier.fillMaxSize().background(Aurora.colors.background)) {
                        WorkbenchScreen(GalleryCatalog.requireById("alert"), {}, compact = width == 320)
                    }
                }
            }
            onNodeWithTag("storyboard-expand").performClick()
            waitUntil(timeoutMillis = 10000) { onAllNodesWithTag("motion-curve").fetchSemanticsNodes().isNotEmpty() }
            fun seek(ms: Float) {
                onNodeWithTag("motion-curve").performSemanticsAction(SemanticsActions.SetProgress) { check(it(ms)) }
                waitForIdle()
            }
            fun capture(): IntArray {
                val pixels = onNodeWithTag("live-preview").captureToImage().toPixelMap()
                return IntArray(pixels.width * pixels.height) { pixels[it % pixels.width, it / pixels.width].hashCode() }
            }
            seek(0f)
            val start = capture()
            seek(176f)
            val middle = capture()
            assertFalse(start.contentEquals(middle), "Scrubbing left the live alert unchanged")
            seek(450f)
            val end = capture()
            assertFalse(middle.contentEquals(end))
            seek(176f)
            assertContentEquals(middle, capture())
            seek(0f)
            assertContentEquals(start, capture())
            onNodeWithTag("scenario-open").performClick()
            waitUntil(timeoutMillis = 10000) { onAllNodesWithTag("motion-key-18").fetchSemanticsNodes().isNotEmpty() }
            seek(0f)
            assertContentEquals(end, capture())
            seek(288f)
            assertContentEquals(start, capture())
            seek(0f)
            mainClock.autoAdvance = false
            val play = onNodeWithTag("motion-play")
            play.performClick()
            mainClock.advanceTimeBy(560)
            play.performClick()
            mainClock.advanceTimeByFrame()
            val paused = capture()
            assertFalse(paused.contentEquals(start))
            assertFalse(paused.contentEquals(end))
            mainClock.advanceTimeBy(240)
            assertContentEquals(paused, capture())
            play.performClick()
            mainClock.advanceTimeBy(1400)
            mainClock.autoAdvance = true
            assertContentEquals(start, capture())
            onNodeWithTag("motion-key-0").performClick()
            onNodeWithTag("storyboard-close").performClick()
            val live = hasAnyAncestor(hasTestTag("live-preview"))
            onNode(hasContentDescription(AuroraStrings.FeedbackDismiss.ru) and live).assertIsDisplayed()
        }
    }
}
