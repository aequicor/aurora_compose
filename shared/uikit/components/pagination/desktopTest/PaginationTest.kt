@file:OptIn(androidx.compose.ui.test.ExperimentalTestApi::class)

package ru.aequicor

import androidx.compose.runtime.*
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.test.*
import androidx.compose.ui.test.v2.runDesktopComposeUiTest
import ru.aequicor.uikit.components.AuroraPagination
import ru.aequicor.uikit.theme.*
import ru.aequicor.uikit.tokens.*
import kotlin.test.*

class PaginationTest {
    @Test
    fun jumpAndBoundaries() = runDesktopComposeUiTest(420, 160) {
        var value by mutableStateOf(1)
        setContent {
            CompositionLocalProvider(LocalGalleryLanguage provides GalleryLanguage.Russian) {
                AuroraTheme(ThemeMode.AuroraLight) { AuroraPagination(value, 24, { value = it }) }
            }
        }
        onNodeWithContentDescription(AuroraStrings.PagerBack.ru).assertIsNotEnabled()
        onNodeWithContentDescription(AuroraStrings.PagerGo.ru + " 6").performClick()
        onNodeWithText("6").assertIsSelected()
        onNodeWithText("7").requestFocus().performKeyInput { pressKey(Key.Enter) }
        onNodeWithText("7").assertIsSelected()
        onNodeWithText("24").performTouchInput { click() }
        onNodeWithContentDescription(AuroraStrings.PagerNext.ru).assertIsNotEnabled()
        runOnIdle { assertEquals(24, value) }
    }

    @Test
    fun changingDirectionMidFlightReturnsToFirstPage() = runDesktopComposeUiTest(360, 110) {
        var page by mutableStateOf(1)
        setContent {
            AuroraTheme(ThemeMode.AuroraLight) { AuroraPagination(page, 24, { page = it }) }
        }
        val marker = onNodeWithTag("pagination-marker", true)
        val origin = marker.fetchSemanticsNode().boundsInRoot.left
        mainClock.autoAdvance = false
        onNodeWithText("3").performClick()
        mainClock.advanceTimeBy(64)
        assertTrue(marker.fetchSemanticsNode().boundsInRoot.left > origin)
        onNodeWithText("1").performClick()
        mainClock.advanceTimeBy(350)
        assertEquals(origin, marker.fetchSemanticsNode().boundsInRoot.left)
        mainClock.autoAdvance = true
        onNodeWithText("1").assertIsSelected()
    }

    @Test
    fun glide() = recordMotion("pagination", "press", 360, 72, 24,
        keyframes = listOf(0, 1, 3, 5, 8, 12, 24),
        content = {
            var page by remember { mutableStateOf(1) }
            AuroraPagination(page, 24, { page = it })
        },
        measure = { mapOf("travel" to onNodeWithTag("pagination-marker", true).fetchSemanticsNode().boundsInRoot.left) },
    ) { frame ->
        if (frame == 1) onNodeWithText("3").performMouseInput { moveTo(center); press() }
        if (frame == 3) onNodeWithText("3").performMouseInput { release() }
    }
}
