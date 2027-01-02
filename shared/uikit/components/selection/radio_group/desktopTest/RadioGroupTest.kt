@file:OptIn(androidx.compose.ui.test.ExperimentalTestApi::class)

package ru.aequicor

import androidx.compose.foundation.layout.Column
import androidx.compose.runtime.*
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.test.*
import androidx.compose.ui.test.v2.runDesktopComposeUiTest
import ru.aequicor.uikit.components.selection.AuroraRadioGroup
import ru.aequicor.uikit.theme.*
import kotlin.test.*

class RadioGroupTest {
    private val options = listOf("PDF", "SVG", "PNG")

    @Test
    fun keyboardAndPointer() = runDesktopComposeUiTest(320, 400) {
        var value by mutableStateOf<Int?>(null)
        setContent {
            CompositionLocalProvider(LocalAuroraPreferences provides AuroraPreferences(touchLayout = true, reduceMotion = true)) {
                AuroraTheme(ThemeMode.AuroraDark) {
                    Column {
                        AuroraRadioGroup("Format", options, value, { value = it }, disabledIndices = setOf(1))
                        AuroraRadioGroup("Second", listOf("Other"), 0, {})
                    }
                }
            }
        }
        onNodeWithText("SVG").assertIsNotEnabled().performMouseInput { click() }
        runOnIdle { assertNull(value) }
        onNodeWithText("PDF").requestFocus().performKeyInput { pressKey(Key.Spacebar) }
        onNodeWithText("PDF").assertIsSelected().performKeyInput { pressKey(Key.DirectionDown) }
        onNodeWithText("PNG").assertIsSelected().assertIsFocused().performKeyInput { pressKey(Key.Tab) }
        onNodeWithText("Other").assertIsFocused().performKeyInput { withKeyDown(Key.ShiftLeft) { pressKey(Key.Tab) } }
        onNodeWithText("PNG").assertIsFocused()
        onNodeWithText("PDF").performTouchInput { click() }
        onNodeWithText("PDF").assertIsSelected()
        runOnIdle { assertEquals(0, value) }
    }

    @Test
    fun glide() = recordMotion("radio-group", "press", 300, 160, 24,
        keyframes = listOf(0, 1, 3, 5, 8, 12, 24),
        content = {
            var selected by remember { mutableStateOf(0) }
            AuroraRadioGroup("Format", options, selected, { selected = it })
        },
        measure = { mapOf("travel" to onNodeWithTag("radio-dot", true).fetchSemanticsNode().boundsInRoot.top) },
    ) { frame ->
        if (frame == 1) onNodeWithText("PNG").performMouseInput { moveTo(center); press() }
        if (frame == 3) onNodeWithText("PNG").performMouseInput { release() }
    }
}
