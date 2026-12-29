@file:OptIn(androidx.compose.ui.test.ExperimentalTestApi::class)

package ru.aequicor

import androidx.compose.foundation.layout.*
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.*
import androidx.compose.ui.test.v2.runDesktopComposeUiTest
import androidx.compose.ui.unit.dp
import ru.aequicor.uikit.gallery.demos.CardDemo
import ru.aequicor.uikit.motion.LocalMotionProbe
import ru.aequicor.uikit.motion.MotionProbe
import ru.aequicor.uikit.theme.AuroraTheme
import ru.aequicor.uikit.theme.ThemeMode
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class CardClickTest {
    @Test
    fun quickClickStillShowsPressWhileSizeChanges() = runDesktopComposeUiTest(width = 360, height = 320) {
        val probe = MotionProbe()
        setContent {
            CompositionLocalProvider(LocalMotionProbe provides probe) {
                AuroraTheme(ThemeMode.AuroraLight) {
                    Column(Modifier.padding(8.dp)) {
                        CardDemo(Modifier.testTag("card"))
                    }
                }
            }
        }
        val card = onNodeWithTag("card")
        val start = card.fetchSemanticsNode().boundsInRoot
        mainClock.autoAdvance = false
        card.performMouseInput { moveTo(center); press(); release() }
        val samples = List(32) {
            mainClock.advanceTimeByFrame()
            val bounds = card.fetchSemanticsNode().boundsInRoot
            assertEquals(start.top, bounds.top, 0.1f)
            bounds.height to runOnIdle { probe.read("press")!!.getValue("scale") }
        }
        val end = samples.last().first
        assertTrue(end != start.height)
        assertTrue(samples.any { (height, scale) ->
            height > minOf(start.height, end) && height < maxOf(start.height, end) && scale < .999f
        }, "Press feedback was lost during resize: $samples")
        assertEquals(1f, samples.last().second, .001f)
    }
}
