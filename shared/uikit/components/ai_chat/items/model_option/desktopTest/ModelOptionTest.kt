@file:OptIn(androidx.compose.ui.test.ExperimentalTestApi::class)

package ru.aequicor.chat

import androidx.compose.foundation.layout.width
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.*
import androidx.compose.ui.test.v2.runDesktopComposeUiTest
import androidx.compose.ui.unit.dp
import kotlin.test.*
import ru.aequicor.uikit.components.ai_chat.items.AuroraModelOption
import ru.aequicor.uikit.theme.AuroraTheme
import ru.aequicor.uikit.theme.ThemeMode

class ModelOptionTest {
    @Test
    fun itemDispatchesActivation() = runDesktopComposeUiTest(320, 180) {
        var selected by mutableStateOf(false)
        var enabled by mutableStateOf(true)
        setContent {
            AuroraTheme(ThemeMode.AuroraLight) {
                AuroraModelOption("Option", selected, { selected = true }, Modifier.testTag("item"), enabled = enabled)
            }
        }
        onNodeWithTag("item").assertIsNotSelected().performClick().assertIsSelected()
        runOnIdle { enabled = false }
        onNodeWithTag("item").assertIsNotEnabled().assertIsSelected()
    }

    @Test
    fun wrappedOptionKeepsItsHeightAndSkipsDisabledInput() = runDesktopComposeUiTest(320, 240) {
        var selected by mutableStateOf(false)
        var enabled by mutableStateOf(true)
        var activations = 0
        val name = "Long model option with multiple words"
        val label = "Local provider, $name"
        setContent {
            AuroraTheme(ThemeMode.AuroraDark) {
                AuroraModelOption(name, selected, {
                    activations++
                    selected = !selected
                }, Modifier.width(124.dp).testTag("item"), enabled = enabled, accessibleLabel = label)
            }
        }
        val item = onNodeWithTag("item")
        item.assertWidthIsEqualTo(124.dp).assert(hasContentDescription(label)).assertIsNotSelected()
        val height = item.getUnclippedBoundsInRoot().let { it.bottom - it.top }
        assertTrue(height > 40.dp)
        item.performMouseInput { moveTo(center); press() }
        runOnIdle { assertEquals(0, activations) }
        item.performMouseInput { release(); exit() }
        item.assertIsSelected().assertHeightIsEqualTo(height)
        item.requestFocus().performKeyInput { pressKey(Key.Spacebar) }
        item.assertIsNotSelected().assertHeightIsEqualTo(height)
        runOnIdle { enabled = false }
        item.assertIsNotEnabled().performMouseInput { click() }
        item.performTouchInput { click() }
        runOnIdle { assertEquals(2, activations) }
    }
}
