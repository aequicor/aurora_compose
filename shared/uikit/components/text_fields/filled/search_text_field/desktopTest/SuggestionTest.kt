@file:OptIn(androidx.compose.ui.test.ExperimentalTestApi::class)

package ru.aequicor

import androidx.compose.foundation.layout.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.test.*
import androidx.compose.ui.test.v2.runDesktopComposeUiTest
import androidx.compose.ui.unit.dp
import kotlin.test.*
import ru.aequicor.uikit.components.text_fields.filled.AuroraSearchTextField
import ru.aequicor.uikit.theme.*

class SuggestionTest {
    @Test
    fun typingArrowsAndDismissalKeepTheEditorActive() = runDesktopComposeUiTest(width = 320, height = 420) {
        var query by mutableStateOf("")
        setContent {
            AuroraTheme(ThemeMode.AuroraLight) {
                Box(Modifier.fillMaxSize().padding(12.dp)) {
                    AuroraSearchTextField(query, { query = it }, "Project",
                        suggestions = listOf("Aurora", "Aurum", "Studio"))
                }
            }
        }
        val input = onNode(hasSetTextAction())
        input.performMouseInput { click() }
        input.performTextInput("au")
        onNodeWithText("Studio").assertDoesNotExist()
        onNodeWithText("Aurum").assertIsDisplayed()
        input.performKeyInput { pressKey(Key.DirectionDown); pressKey(Key.DirectionDown) }
        onNodeWithText("Aurum").assertIsSelected()
        input.performKeyInput { pressKey(Key.Enter) }
        input.assertIsFocused()
        assertEquals("Aurum", query)
        input.performTextReplacement("xyz")
        onNodeWithText("Проектов не найдено").assertIsDisplayed()
        input.performKeyInput { pressKey(Key.Escape) }
        onNodeWithText("Проектов не найдено").assertDoesNotExist()
        input.assertIsFocused().performTextReplacement("st")
        input.performMouseInput { moveTo(bottomCenter); moveBy(androidx.compose.ui.geometry.Offset(0f, 3f)) }
        onNodeWithText("Studio").performMouseInput { moveTo(center); click() }
        assertEquals("Studio", query)
    }
}
