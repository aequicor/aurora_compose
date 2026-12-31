@file:OptIn(androidx.compose.ui.test.ExperimentalTestApi::class)

package ru.aequicor.chat

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toPixelMap
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.*
import androidx.compose.ui.test.v2.runDesktopComposeUiTest
import androidx.compose.ui.unit.dp
import kotlin.test.*
import kotlin.time.Duration
import ru.aequicor.uikit.components.ai_chat.items.AuroraModelOption
import ru.aequicor.uikit.theme.*
import ru.aequicor.uikit.tokens.AuroraMotion

class AiChatModelOptionMotionTest {
    @Test fun interruptedHoverAndPointerSelectionKeepTheWholeRow() {
        for (theme in ThemeMode.entries) runDesktopComposeUiTest(320, 180) {
            var chosen by mutableStateOf(false)
            var idle = Color.Unspecified
            var hover = Color.Unspecified
            var current = Color.Unspecified
            setContent {
                AuroraTheme(theme) {
                    idle = Aurora.colors.menuSurface
                    hover = Aurora.colors.chatPickerHover
                    current = Aurora.colors.chatPickerCurrent
                    Column(Modifier.fillMaxSize().background(idle).padding(12.dp)) {
                        AuroraModelOption("Fast", chosen, { chosen = true }, Modifier.testTag("fast"))
                        AuroraModelOption("Deep", !chosen, { chosen = false }, Modifier.testTag("deep"))
                    }
                }
            }
            val fast = onNodeWithTag("fast")
            val deep = onNodeWithTag("deep")
            val bounds = fast.fetchSemanticsNode().boundsInRoot
            fun surface(): Color {
                val image = fast.captureToImage().toPixelMap()
                val y = image.height / 2
                val fill = image[8, y]
                for (x in listOf(0, 1, image.width - 2, image.width - 1)) {
                    assertEquals(fill, image[x, y], "$theme unexpected outline at $x")
                }
                assertEquals(bounds, fast.fetchSemanticsNode().boundsInRoot)
                return fill
            }
            fun frames(count: Int) = List(count) {
                mainClock.advanceTimeByFrame()
                surface()
            }
            assertEquals(idle, surface())
            mainClock.autoAdvance = false
            fast.performMouseInput { moveTo(center) }
            val entering = frames(14)
            assertTrue(entering.any { it != idle && it != hover }, "$theme abrupt hover")
            assertEquals(hover, entering.last())
            deep.performMouseInput { moveTo(center) }
            val leaving = frames(5)
            assertTrue(leaving.last() != hover && leaving.last() != idle)
            fast.performMouseInput { moveTo(center) }
            val returning = frames(14)
            assertFalse(idle in returning, "$theme interrupted fade restarted at rest")
            assertEquals(hover, returning.last())
            fast.performMouseInput { press() }
            assertEquals(hover, frames(2).last())
            fast.assertIsNotSelected()
            fast.performMouseInput { release() }
            assertEquals(current, frames(2).last())
            fast.assertIsSelected()
            onRoot().performMouseInput { moveTo(topLeft) }
            assertEquals(current, frames(12).last())
            mainClock.autoAdvance = true
            fast.requestFocus().performKeyInput { pressKey(Key.Tab) }
            deep.assertIsFocused().performKeyInput { withKeyDown(Key.ShiftLeft) { pressKey(Key.Tab) } }
            fast.assertIsFocused().assertIsSelected()
            fast.performMouseInput { click() }
            assertEquals(current, surface())
        }
    }

    @Test fun zeroDurationAndUnavailableRowsHaveNoIntermediateFill() {
        for (theme in ThemeMode.entries) runDesktopComposeUiTest(320, 160) {
            var idle = Color.Unspecified
            var hover = Color.Unspecified
            setContent {
                AuroraTheme(theme, motion = AuroraMotion(fast = Duration.ZERO)) {
                    idle = Aurora.colors.menuSurface
                    hover = Aurora.colors.chatPickerHover
                    Column(Modifier.fillMaxSize().background(idle).padding(12.dp)) {
                        AuroraModelOption("Fast", false, {}, Modifier.testTag("fast"))
                        AuroraModelOption("Deep", false, { fail("Disabled row activated") },
                            Modifier.testTag("deep"), enabled = false)
                    }
                }
            }
            val fast = onNodeWithTag("fast")
            val deep = onNodeWithTag("deep")
            fun SemanticsNodeInteraction.fill() = captureToImage().toPixelMap()[6, 20]
            mainClock.autoAdvance = false
            fast.performMouseInput { moveTo(center) }
            repeat(4) {
                mainClock.advanceTimeByFrame()
                assertTrue(fast.fill() in listOf(idle, hover))
            }
            assertEquals(hover, fast.fill())
            deep.assertIsNotEnabled().performMouseInput { moveTo(center); click() }
            repeat(4) { mainClock.advanceTimeByFrame() }
            assertEquals(idle, fast.fill())
            assertEquals(idle, deep.fill())
            mainClock.autoAdvance = true
            deep.performMouseInput { exit() }
            deep.performTouchInput { click() }
        }
    }
}
