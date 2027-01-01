@file:OptIn(androidx.compose.ui.test.ExperimentalTestApi::class)

package ru.aequicor.chat

import androidx.compose.runtime.*
import androidx.compose.ui.graphics.toPixelMap
import androidx.compose.ui.test.*
import androidx.compose.ui.test.v2.runDesktopComposeUiTest
import kotlin.test.*
import kotlin.time.Duration.Companion.minutes
import ru.aequicor.uikit.gallery.GalleryCatalog
import ru.aequicor.uikit.theme.AuroraTheme
import ru.aequicor.uikit.theme.ThemeMode
import ru.aequicor.uikit.tokens.AuroraStrings as S
import ru.aequicor.uikit.tokens.GalleryLanguage
import ru.aequicor.uikit.tokens.LocalGalleryLanguage

class RunningHistoryTest {
    @Test fun firstThoughtBelongsToTheTimeline() {
        val entry = GalleryCatalog.requireById("agent-chat")
        for (width in listOf(1280, 320)) runDesktopComposeUiTest(width, 1040, testTimeout = 4.minutes) {
            var language by mutableStateOf(GalleryLanguage.Russian)
            var mode by mutableStateOf(ThemeMode.AuroraLight)
            setContent {
                CompositionLocalProvider(LocalGalleryLanguage provides language) {
                    AuroraTheme(mode) { entry.content() }
                }
            }
            val selector = onNodeWithTag("preview-state").fetchSemanticsNode().boundsInRoot
            for (index in listOf(2, 11)) { // Working and Offline share the same reply.
                scenario(index)
                for (theme in ThemeMode.entries) for (locale in GalleryLanguage.entries) {
                    runOnIdle { language = locale; mode = theme }
                    mainClock.advanceTimeBy(480)
                    assertEquals(selector, onNodeWithTag("preview-state").fetchSemanticsNode().boundsInRoot)
                    onNodeWithTag("activity-result").assertDoesNotExist()
                    onNodeWithTag("step-intro").assertDoesNotExist()
                    onNodeWithTag("tool-compile").assertIsDisplayed()
                    val thought = onNodeWithTag("tool-intro")
                    val summary = onNodeWithText(S.ChatDemoWorkSummary.resolve(locale), useUnmergedTree = true)
                    fun checkTimeline() {
                        val first = thought.assertIsDisplayed().fetchSemanticsNode().boundsInRoot
                        val result = summary.assertIsDisplayed().fetchSemanticsNode().boundsInRoot
                        val next = onNodeWithTag("step-compile").assertIsDisplayed().fetchSemanticsNode().boundsInRoot
                        assertTrue(first.bottom <= result.top && result.bottom <= next.top)
                        assertEquals(first.left, next.left)
                        // The desktop axis runs 5 dp inside the row, at density 1.
                        val pixels = captureToImage().toPixelMap()
                        val x = first.left.toInt() + 5
                        val center = first.center.y.toInt()
                        assertEquals(pixels[x, center - 2], pixels[x, center], "Hollow first marker")
                        for (y in center until next.top.toInt()) {
                            assertNotEquals(pixels[x + 7, y], pixels[x, y], "Broken timeline at $y")
                        }
                    }
                    checkTimeline()
                    if (locale == GalleryLanguage.Russian) {
                        chatCapture("running-$index-$width-$theme")
                        thought.performClick()
                        mainClock.advanceTimeBy(500)
                        onNodeWithTag("tool-output-intro").assertIsDisplayed()
                        checkTimeline()
                        thought.performClick()
                        mainClock.advanceTimeBy(500)
                        onNodeWithTag("tool-preview-intro").assertIsDisplayed()
                        checkTimeline()
                    }
                }
            }
        }
    }
}
