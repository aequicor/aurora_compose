@file:OptIn(androidx.compose.ui.test.ExperimentalTestApi::class)

package ru.aequicor

import androidx.compose.foundation.layout.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.*
import androidx.compose.ui.test.v2.runDesktopComposeUiTest
import androidx.compose.ui.unit.dp
import ru.aequicor.uikit.components.AuroraButton
import ru.aequicor.uikit.components.AuroraIconButton
import ru.aequicor.uikit.components.AuroraText
import ru.aequicor.uikit.motion.ControlMotion
import ru.aequicor.uikit.theme.AuroraTheme
import ru.aequicor.uikit.theme.ThemeMode
import kotlin.test.*

class AdaptiveButtonTest {
    @Test
    fun busyActionAnnouncesWorkWithoutDispatchingTwiceOrMovingItsNeighbour() =
        runDesktopComposeUiTest(width = 500, height = 220) {
            var calls = 0
            var busy by mutableStateOf(false)
            var enabled by mutableStateOf(true)
            setContent {
                AuroraTheme(ThemeMode.AuroraDark) {
                    Row {
                        AuroraButton(
                            text = "Проверить подключение",
                            onClick = { calls++ },
                            enabled = enabled,
                            modifier = Modifier.width(170.dp).testTag("connect"),
                            busy = busy,
                            busyLabel = "Подключение…",
                            minHeight = 48.dp,
                        )
                        AuroraIconButton("Настройки", { calls++ }, enabled = enabled, targetSize = 48.dp) {
                            AuroraText("…")
                        }
                    }
                }
            }
            val button = onNodeWithTag("connect")
            val icon = onNodeWithContentDescription("Настройки")
            icon.assertWidthIsEqualTo(48.dp).assertHeightIsEqualTo(48.dp)
            button.assertHeightIsAtLeast(48.dp)
            val size = button.fetchSemanticsNode().size
            val before = icon.fetchSemanticsNode().boundsInWindow
            button.performMouseInput { click() }
            runOnIdle { busy = true }
            button.assertIsNotEnabled().assert(hasStateDescription("Подключение…"))
            button.performMouseInput { click() }
            mainClock.advanceTimeBy(320)
            button.performTouchInput { click() }
            assertEquals(size, button.fetchSemanticsNode().size)
            assertEquals(before, icon.fetchSemanticsNode().boundsInWindow)
            icon.requestFocus().performKeyInput { pressKey(Key.Enter) }
            runOnIdle {
                assertEquals(2, calls)
                enabled = false
                busy = false
            }
            button.assertIsNotEnabled()
            icon.assertIsNotEnabled().performMouseInput { click() }
            runOnIdle {
                assertEquals(2, calls)
                enabled = true
            }
            button.assertIsEnabled().requestFocus().performKeyInput { pressKey(Key.Enter) }
            runOnIdle { assertEquals(3, calls) }
        }

    @Test
    fun aShortOperationCancelsThePendingProgressIndicator() = runDesktopComposeUiTest {
        mainClock.autoAdvance = false
        var busy by mutableStateOf(false)
        var showing = false
        setContent {
            AuroraTheme(ThemeMode.AuroraLight) {
                val visible = ControlMotion.busyVisible(busy)
                SideEffect { showing = visible }
            }
        }
        mainClock.advanceTimeByFrame()
        runOnUiThread { busy = true }
        mainClock.advanceTimeBy(32)
        assertFalse(showing)
        runOnUiThread { busy = false }
        mainClock.advanceTimeBy(500)
        assertFalse(showing)
        runOnUiThread { busy = true }
        mainClock.advanceTimeBy(500)
        assertTrue(showing)
        runOnUiThread { busy = false }
        mainClock.advanceTimeByFrame()
        assertFalse(showing)
    }
}
