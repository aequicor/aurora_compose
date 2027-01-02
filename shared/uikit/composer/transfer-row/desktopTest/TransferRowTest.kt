@file:OptIn(androidx.compose.ui.test.ExperimentalTestApi::class)

package ru.aequicor

import androidx.compose.ui.test.*
import androidx.compose.ui.test.v2.runDesktopComposeUiTest
import kotlin.test.Test
import ru.aequicor.specimens.TransferRowSample
import ru.aequicor.uikit.theme.*
import ru.aequicor.uikit.tokens.AuroraStrings as S

class TransferRowTest {
    @Test
    fun retryProgressCompletionRemoveAndRestore() = runDesktopComposeUiTest(320, 360) {
        setContent { AuroraTheme(ThemeMode.AuroraDark) { TransferRowSample() } }
        val retry = onNodeWithContentDescription(S.Retry.ru + " · design.pdf")
        retry.performMouseInput { click() }
        retry.assertDoesNotExist()
        onNodeWithContentDescription(S.Loading.ru).assertIsDisplayed()
        onNodeWithText(S.Done.ru).performTouchInput { click() }
        onNodeWithContentDescription(S.Done.ru).assertIsDisplayed()
        onNodeWithContentDescription(S.TransferRemove.ru + " · design.pdf").performClick()
        onNodeWithText("design.pdf").assertDoesNotExist()
        onNodeWithText(S.Reset.ru).performClick()
        retry.assertIsDisplayed()
    }
}
