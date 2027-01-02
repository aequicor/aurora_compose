@file:OptIn(androidx.compose.ui.test.ExperimentalTestApi::class)

package ru.aequicor

import androidx.compose.foundation.layout.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.test.*
import androidx.compose.ui.test.v2.runDesktopComposeUiTest
import androidx.compose.ui.unit.dp
import ru.aequicor.uikit.components.dropdown.AuroraSelect
import ru.aequicor.uikit.theme.*
import kotlin.test.*

class SelectMenuTest {
    @Test
    fun selectSkipAndCancel() = runDesktopComposeUiTest(320, 440) {
        var value by mutableStateOf<Int?>(null)
        var enabled by mutableStateOf(true)
        setContent {
            AuroraTheme(ThemeMode.AuroraLight) {
                Box(Modifier.fillMaxSize(), contentAlignment = Alignment.BottomEnd) {
                    AuroraSelect(listOf("PDF", "SVG", "PNG"), value, { value = it }, "Format",
                        enabled = enabled, disabledIndices = setOf(1))
                }
            }
        }
        onNodeWithText("Format").requestFocus().performKeyInput { pressKey(Key.DirectionDown) }
        onNodeWithText("SVG").assertIsNotEnabled()
        onNodeWithText("PDF").assertIsFocused().performKeyInput { pressKey(Key.DirectionDown) }
        onNodeWithText("PNG").assertIsFocused().performKeyInput { pressKey(Key.Enter) }
        mainClock.advanceTimeBy(500)
        runOnIdle { assertEquals(2, value) }
        onNodeWithText("PNG").assertIsFocused().performKeyInput { pressKey(Key.Enter) }
        onNodeWithText("PDF").performKeyInput { pressKey(Key.Escape) }
        mainClock.advanceTimeBy(500)
        onNodeWithText("PNG").assertIsFocused().performMouseInput { click() }
        onNodeWithText("PDF").assertIsDisplayed().performTouchInput { click() }
        mainClock.advanceTimeBy(500)
        runOnIdle { assertEquals(0, value); enabled = false }
        onNodeWithText("PDF").assertIsNotEnabled()
    }

    @Test
    fun unavailableOptionsCannotOpenOrRetainPopup() = runDesktopComposeUiTest(320, 400) {
        var options by mutableStateOf(emptyList<String>())
        var blocked by mutableStateOf(emptySet<Int>())
        setContent {
            AuroraTheme(ThemeMode.AuroraDark) {
                AuroraSelect(options, null, { fail("Unexpected selection") }, "Format", disabledIndices = blocked)
            }
        }
        val field = onNodeWithText("Format")
        field.assertIsNotEnabled()
        runOnIdle { options = listOf("PDF", "PNG") }
        field.assertIsEnabled().performMouseInput { click() }
        onNodeWithText("PNG").assertIsDisplayed()
        runOnIdle { blocked = setOf(0, 1) }
        field.assertIsNotEnabled()
        onNodeWithText("PNG").assertDoesNotExist()
    }

    @Test
    fun opening() = recordMotion("select", "open", 320, 240, 24,
        keyframes = listOf(0, 1, 3, 5, 9, 14, 24),
        content = {
            Box(Modifier.fillMaxSize().padding(top = 16.dp), contentAlignment = Alignment.TopCenter) {
                AuroraSelect(listOf("PDF", "SVG", "PNG"), 0, {}, "Format")
            }
        },
        probeKey = "dropdown-menu",
        measure = { mapOf("height" to (onAllNodesWithText("PNG").fetchSemanticsNodes()
            .firstOrNull()?.boundsInRoot?.height ?: 0f)) },
    ) { frame ->
        if (frame == 1) onNodeWithText("PDF").performMouseInput { moveTo(center); press() }
        if (frame == 3) onNodeWithText("PDF").performMouseInput { release() }
    }
}
