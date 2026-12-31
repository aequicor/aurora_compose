@file:OptIn(androidx.compose.ui.test.ExperimentalTestApi::class)

package ru.aequicor

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.toPixelMap
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.test.*
import androidx.compose.ui.test.v2.runDesktopComposeUiTest
import androidx.compose.ui.unit.dp
import kotlin.test.*
import ru.aequicor.uikit.components.text_fields.underlined.AuroraUnderlinedTextArea
import ru.aequicor.uikit.components.text_fields.underlined.AuroraUnderlinedTextField
import ru.aequicor.uikit.theme.*
import ru.aequicor.uikit.tokens.AuroraFocus
import ru.aequicor.uikit.tokens.FieldBorder

class UnderlinedFieldsTest {
    @Test
    fun sharedBorderAndFixedLabelsSurviveFocusChanges() {
        for (mode in ThemeMode.entries) runDesktopComposeUiTest(width = 320, height = 480) {
            var border by mutableStateOf(FieldBorder.Underline)
            var value by mutableStateOf("")
            setContent {
                AuroraTheme(mode, focus = AuroraFocus(underlinedBorder = border)) {
                    Column(Modifier.fillMaxSize().background(Aurora.colors.background).padding(16.dp)) {
                        AuroraUnderlinedTextField(value, { value = it }, "Title")
                        AuroraUnderlinedTextArea("Notes", {}, "Details", errorText = "Required")
                        AuroraUnderlinedTextField("", {}, "Disabled", enabled = false)
                    }
                }
            }
            val fields = onAllNodes(hasSetTextAction())
            fun edges(index: Int) = fields[index].captureToImage().toPixelMap().let {
                listOf(it[0, it.height / 2], it[it.width - 10, it.height / 2], it[it.width / 2, it.height - 1])
            }
            val labels = listOf("Title", "Details")
            fun positions() = labels.map { onNodeWithText(it).fetchSemanticsNode().boundsInRoot }
            val before = positions()
            val lines = List(2) { edges(it) }
            for (line in lines) {
                assertEquals(line[0], line[1])
                assertNotEquals(line[1], line[2])
            }
            assertNotEquals(lines[0][2], lines[1][2])
            fields[0].performMouseInput { moveTo(center); press() }
            assertEquals(lines[0], edges(0))
            fields[0].performMouseInput { release(); exit() }
            fields[0].assertIsFocused().performTextInput("A")
            assertEquals("A", value)
            fields[0].performKeyInput { pressKey(Key.Tab) }
            fields[1].assertIsFocused().performTouchInput { click() }
            fields[1].performKeyInput { withKeyDown(Key.ShiftLeft) { pressKey(Key.Tab) } }
            fields[0].assertIsFocused()
            onNodeWithContentDescription("Disabled").assertIsNotEnabled()
            onNodeWithText("Required").assertIsDisplayed()
            assertEquals(before, positions())
            assertEquals(lines, List(2) { edges(it) })
            runOnUiThread { border = FieldBorder.None }
            for (index in 0..1) assertEquals(1, edges(index).distinct().size)
        }
    }
}
