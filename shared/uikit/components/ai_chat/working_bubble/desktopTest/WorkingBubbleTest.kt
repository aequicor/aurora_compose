@file:OptIn(androidx.compose.ui.test.ExperimentalTestApi::class)

package ru.aequicor.chat

import androidx.compose.foundation.layout.Row
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.*
import androidx.compose.ui.test.v2.runDesktopComposeUiTest
import kotlin.test.*
import kotlin.time.Duration
import ru.aequicor.uikit.components.ai_chat.AuroraWorkingBubble
import ru.aequicor.uikit.motion.LocalMotionProbe
import ru.aequicor.uikit.motion.MotionProbe
import ru.aequicor.uikit.theme.*
import ru.aequicor.uikit.tokens.AuroraMotion

class WorkingBubbleTest {
    @Test fun hoverCanReverseAndTheOuterEdgeRemainsClickable() {
        for (mode in ThemeMode.entries) runDesktopComposeUiTest(160, 100) {
            val probe = MotionProbe()
            var clicks = 0
            var reduced by mutableStateOf(false)
            var enabled by mutableStateOf(true)
            mainClock.autoAdvance = false
            setContent {
                val motion = if (reduced) AuroraMotion(fast = Duration.ZERO, normal = Duration.ZERO) else AuroraMotion()
                AuroraTheme(mode, motion = motion) {
                    CompositionLocalProvider(LocalMotionProbe provides probe) {
                        AuroraWorkingBubble({ clicks++ }, Modifier.testTag("bubble"), label = "Latest", enabled = enabled)
                    }
                }
            }
            mainClock.advanceTimeByFrame()
            val button = onNodeWithContentDescription("Latest").assertHasClickAction()
            val initial = button.fetchSemanticsNode().boundsInRoot
            fun sample(key: String = "hover") = runOnIdle { probe.read("working-bubble")!!.getValue(key) }
            fun tick(ms: Long) { mainClock.advanceTimeBy(ms); waitForIdle() }
            tick(48)
            val phase = sample("phase")
            tick(160)
            assertNotEquals(phase, sample("phase"))
            button.performMouseInput { moveTo(center) }
            tick(64)
            val partial = sample()
            assertTrue(partial > 0f && partial < 1f)
            button.performMouseInput { moveTo(Offset(width + 10f, center.y)) }
            tick(64)
            assertTrue(sample() < partial)
            button.performMouseInput { moveTo(Offset(1f, center.y)) }
            tick(250)
            assertEquals(1f, sample())
            assertEquals(initial, button.fetchSemanticsNode().boundsInRoot)
            button.performMouseInput { press() }
            tick(48)
            assertEquals(0, clicks)
            button.performMouseInput { release(); moveTo(Offset(width + 10f, center.y)) }
            tick(240)
            assertEquals(1, clicks)
            assertEquals(0f, sample())
            runOnIdle { reduced = true }
            tick(64)
            assertEquals(0f, sample("phase"))
            button.performTouchInput { click() }
            tick(64)
            assertEquals(2, clicks)
            runOnIdle { enabled = false }
            tick(64)
            button.assertIsNotEnabled().performTouchInput { click() }
            tick(64)
            assertEquals(2, clicks)
        }
    }

    @Test fun keyboardNavigationAfterClick() = runDesktopComposeUiTest(180, 90) {
        var activated = 0
        setContent {
            AuroraTheme(ThemeMode.AuroraDark, palette = AuroraPalette.Monochrome) {
                Row {
                    AuroraWorkingBubble({}, Modifier.testTag("first"))
                    AuroraWorkingBubble({ activated++ }, Modifier.testTag("second"))
                }
            }
        }
        val first = onNodeWithTag("first")
        val second = onNodeWithTag("second")
        first.performMouseInput { click() }
        first.requestFocus()
        first.performKeyInput { pressKey(Key.Tab) }
        second.assertIsFocused().performKeyInput { pressKey(Key.Enter); pressKey(Key.Spacebar) }
        assertEquals(2, activated)
        second.performKeyInput { withKeyDown(Key.ShiftLeft) { pressKey(Key.Tab) } }
        first.assertIsFocused()
    }
}
