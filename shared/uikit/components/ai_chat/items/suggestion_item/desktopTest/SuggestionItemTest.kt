@file:OptIn(androidx.compose.ui.test.ExperimentalTestApi::class)

package ru.aequicor.chat

import androidx.compose.runtime.*
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toPixelMap
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.test.*
import androidx.compose.ui.test.v2.runDesktopComposeUiTest
import androidx.compose.ui.unit.dp
import kotlin.test.*
import kotlin.time.Duration
import ru.aequicor.uikit.components.ai_chat.*
import ru.aequicor.uikit.components.ai_chat.items.AuroraSuggestionItem
import ru.aequicor.uikit.theme.*
import ru.aequicor.uikit.tokens.AuroraMotion
import ru.aequicor.uikit.tokens.AuroraSpacing
import ru.aequicor.uikit.chat.*

class SuggestionItemTest {
    @Test fun detailDoesNotMoveTheFirstLineIcon() = runDesktopComposeUiTest(320, 220) {
        val title = "Open documentation"
        var detail by mutableStateOf<String?>(null)
        var iconTint = Color.Unspecified
        setContent {
            AuroraTheme(ThemeMode.AuroraLight, motion = AuroraMotion(normal = Duration.ZERO)) {
                iconTint = Aurora.colors.primary
                AuroraSuggestionItem(CompletionItem("docs", title, "Files", CompletionAction.Insert(title), detail), {})
            }
        }
        val target = onNodeWithTag("suggestion-docs")
        fun iconRows(): List<Int> {
            val pixels = target.captureToImage().toPixelMap()
            return (0 until pixels.height).filter { y ->
                (8 until 26).any { x -> pixels[x, y] == iconTint }
            }
        }

        val originalRows = iconRows()
        assertTrue(originalRows.isNotEmpty())
        runOnIdle { detail = "Compare all supported environments on the latest release of this application" }
        onNodeWithText(checkNotNull(detail), useUnmergedTree = true).assertIsDisplayed()
        assertEquals(originalRows, iconRows())
    }


    @Test fun selectionAndFocusAreIndependent() = runDesktopComposeUiTest(320, 320) {
        val detail = "Open the current documentation in a browser to compare all supported platforms and screen sizes"
        val option = CompletionItem("doc", "Read the latest application guide", "Docs",
            CompletionAction.Link("https://example.org"), detail)
        val choices = mutableListOf<CompletionItem>()
        var selected by mutableStateOf(false)
        setContent {
            AuroraTheme(ThemeMode.AuroraDark, spacing = AuroraSpacing(small = 11.dp),
                motion = AuroraMotion(normal = Duration.ZERO, fast = Duration.ZERO)) {
                AuroraSuggestionItem(option, { choices += it }, selected = selected)
            }
        }
        val target = onNodeWithTag("suggestion-doc")
        target.assertIsNotSelected().performMouseInput { moveTo(center); press(); release(); exit() }
        target.assertIsNotSelected().requestFocus().performKeyInput { pressKey(Key.Enter) }
        target.assertIsFocused().assertIsNotSelected()
        runOnIdle { selected = true }
        target.assertIsSelected().performTouchInput { click() }
        waitForIdle()
        assertEquals(3, choices.size)
        choices.forEach { assertSame(option, it) }
        val titleBounds = onNodeWithText(option.title, useUnmergedTree = true).fetchSemanticsNode().boundsInRoot
        val detailBounds = onNodeWithText(detail, useUnmergedTree = true).fetchSemanticsNode().boundsInRoot
        assertTrue(detailBounds.top >= titleBounds.bottom)
        assertTrue(detailBounds.height > 30)
        assertTrue(target.fetchSemanticsNode().size.height > 60)
    }

    @Test fun allActionKindsRetainIdentityWhenTheRowIsReused() = runDesktopComposeUiTest(380, 240) {
        val actions = listOf(
            CompletionAction.Insert("A"), CompletionAction.Custom("go"),
            CompletionAction.Link("https://example.org"),
            CompletionAction.Attach(ChatFile("doc", "README.md", "text/markdown")),
        )
        var item by mutableStateOf(CompletionItem("a", "Example", "Docs", actions.first()))
        var chosen by mutableStateOf<CompletionItem?>(null)
        setContent {
            AuroraTheme(ThemeMode.AuroraLight) { AuroraSuggestionItem(item, { chosen = it }) }
        }
        for (action in actions) {
            runOnIdle { item = item.copy(action = action) }
            onNodeWithTag("suggestion-a").performClick()
            runOnIdle { assertSame(item, chosen) }
        }
        onNodeWithText("Docs").assertDoesNotExist()
    }
}
