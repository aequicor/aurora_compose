@file:OptIn(androidx.compose.ui.test.ExperimentalTestApi::class)

package ru.aequicor

import androidx.compose.ui.input.key.Key
import androidx.compose.ui.test.*
import androidx.compose.ui.test.v2.runDesktopComposeUiTest
import kotlin.test.Test
import ru.aequicor.specimens.AvatarGroupSample
import ru.aequicor.uikit.theme.*

class AvatarGroupTest {
    @Test
    fun counterOpensWithKeyboardAndClosesWithTouch() = runDesktopComposeUiTest(260, 420) {
        setContent { AuroraTheme(ThemeMode.AuroraLight) { AvatarGroupSample() } }
        onNodeWithText("Alex Chen").assertDoesNotExist()
        onNodeWithText("+2").requestFocus().performKeyInput { pressKey(Key.Enter) }
        onNodeWithText("Alex Chen").assertIsDisplayed()
        onNodeWithText("−").performTouchInput { click() }
        onNodeWithText("Alex Chen").assertDoesNotExist()
        onNodeWithText("+2").assertIsDisplayed()
    }
}
