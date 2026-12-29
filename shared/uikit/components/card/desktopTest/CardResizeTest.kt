@file:OptIn(androidx.compose.ui.test.ExperimentalTestApi::class)

package ru.aequicor

import androidx.compose.foundation.layout.*
import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.*
import androidx.compose.ui.test.v2.runDesktopComposeUiTest
import androidx.compose.ui.unit.dp
import ru.aequicor.uikit.components.AuroraCard
import ru.aequicor.uikit.gallery.demos.CardDemo
import ru.aequicor.uikit.theme.AuroraTheme
import ru.aequicor.uikit.theme.ThemeMode
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class CardResizeTest {
    @Test
    fun contentResizesBothAxesAndMovesTheFollowingRow() = runDesktopComposeUiTest(width = 360, height = 400) {
        val large = mutableStateOf(false)
        setContent {
            AuroraTheme(ThemeMode.AuroraLight) {
                Column {
                    AuroraCard(Modifier.testTag("card")) {
                        Box(if (large.value) Modifier.size(200.dp, 144.dp) else Modifier.size(80.dp, 44.dp))
                    }
                    Spacer(Modifier.size(8.dp).testTag("next"))
                }
            }
        }
        waitForIdle()
        mainClock.autoAdvance = false
        fun bounds() = onNodeWithTag("card").fetchSemanticsNode().boundsInRoot
        val small = bounds()
        fun resize(expand: Boolean) {
            runOnUiThread { large.value = expand }
            mainClock.advanceTimeBy(96)
            val mid = bounds()
            assertTrue(mid.width > small.width && mid.width < small.width + 120f, "width at 96 ms: ${mid.width}")
            assertTrue(mid.height > small.height && mid.height < small.height + 100f, "height at 96 ms: ${mid.height}")
            assertEquals(mid.bottom, onNodeWithTag("next").fetchSemanticsNode().boundsInRoot.top)
        }
        resize(true)
        mainClock.advanceTimeBy(900)
        assertEquals(small.width + 120f, bounds().width)
        assertEquals(small.height + 100f, bounds().height)
        resize(false)
        val interrupted = bounds()
        runOnUiThread { large.value = true }
        mainClock.advanceTimeByFrame()
        assertTrue(kotlin.math.abs(bounds().height - interrupted.height) < 24f)
        mainClock.advanceTimeBy(900)
        assertEquals(small.height + 100f, bounds().height)
        resize(false)
        mainClock.advanceTimeBy(900)
        assertEquals(small, bounds())
    }

    @Test
    fun secondClickReversesTheDemoWhileContentIsFading() = runDesktopComposeUiTest(width = 320, height = 280) {
        setContent {
            AuroraTheme(ThemeMode.AuroraDark) { CardDemo(Modifier.testTag("card"), initiallyExpanded = true) }
        }
        waitForIdle()
        mainClock.autoAdvance = false
        val card = onNodeWithTag("card")
        fun height() = card.fetchSemanticsNode().boundsInRoot.height
        val expanded = height()
        card.performMouseInput { moveTo(center); press(); release() }
        mainClock.advanceTimeBy(96)
        val closing = height()
        assertTrue(closing < expanded, "The edge should move during the outgoing fade")
        card.performMouseInput { moveTo(center); press(); release() }
        mainClock.advanceTimeBy(640)
        assertEquals(expanded, height())
        onNodeWithText("Свернуть").assertExists()
    }
}
