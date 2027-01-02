@file:OptIn(androidx.compose.ui.test.ExperimentalTestApi::class)

package ru.aequicor

import androidx.compose.runtime.*
import androidx.compose.ui.test.*
import ru.aequicor.uikit.composer.AuroraPagedChoice
import androidx.compose.ui.test.v2.runDesktopComposeUiTest
import ru.aequicor.specimens.FormatChoice
import ru.aequicor.uikit.theme.AuroraTheme
import ru.aequicor.uikit.theme.ThemeMode
import kotlin.test.Test

class PagedChoiceTest {
    @Test
    fun emptyAndSinglePageDoNotOfferNavigation() = runDesktopComposeUiTest(320, 340) {
        var values by mutableStateOf(emptyList<String>())
        setContent {
            AuroraTheme(ThemeMode.AuroraLight) {
                AuroraPagedChoice("Format", values, null, {}, 1, { error("No next page") })
            }
        }
        onNodeWithText("0").assertIsDisplayed()
        runOnIdle { values = listOf("SVG") }
        onNodeWithText("1–1 / 1").assertIsDisplayed()
        onNodeWithText("SVG").assertIsNotSelected()
        onNodeWithTag("pagination-marker", true).assertDoesNotExist()
    }

    @Test
    fun globalIndexSurvivesPaging() = runDesktopComposeUiTest(320, 340) {
        setContent { AuroraTheme(ThemeMode.AuroraDark) { FormatChoice() } }
        onNodeWithText("PDF").assertIsSelected()
        onNodeWithText("2").performClick()
        onNodeWithText("JPEG").performClick().assertIsSelected()
        onNodeWithText("1").performClick()
        onNodeWithText("PDF").assertIsNotSelected()
        onNodeWithText("2").performClick()
        onNodeWithText("JPEG").assertIsSelected()
    }
}
