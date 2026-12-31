@file:OptIn(androidx.compose.ui.test.ExperimentalTestApi::class)

package ru.aequicor.chat

import androidx.compose.runtime.*
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.test.*
import androidx.compose.ui.test.v2.runDesktopComposeUiTest
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.withTimeout
import kotlin.test.*
import kotlin.time.Duration
import ru.aequicor.uikit.components.ai_chat.*
import ru.aequicor.uikit.chat.*
import ru.aequicor.uikit.theme.*
import ru.aequicor.uikit.tokens.AuroraMotion
import ru.aequicor.uikit.tokens.AuroraSpacing

class ChatSuggestionsTest {
    private val items = listOf(
        CompletionItem("ada", "Ada", "People", CompletionAction.Insert("Ada")),
        CompletionItem("ada", "Ada.md", "Files", CompletionAction.Link("ada.md")),
        CompletionItem("ada", "Duplicate", "People", CompletionAction.Insert("Duplicate")),
        CompletionItem("alex", "Alex", "People", CompletionAction.Insert("Alex")),
    )

    @Test fun categoriesOwnTheirIdsAndSelectionIsControlled() = runDesktopComposeUiTest(320, 400) {
        val choices = mutableListOf<CompletionItem>()
        var active by mutableIntStateOf(1)
        setContent {
            AuroraTheme(ThemeMode.AuroraDark, spacing = AuroraSpacing(small = 10.dp)) {
                AuroraChatSuggestions(items, { choices += it }, selectedIndex = active)
            }
        }
        onNodeWithText("Duplicate").assertDoesNotExist()
        onNodeWithText("People").assertIsDisplayed()
        onNodeWithText("Files").assertIsDisplayed()
        onNodeWithTag("suggestion-alex").assertIsSelected()
        onNodeWithText("Ada.md").performTouchInput { click() }
        onNodeWithTag("suggestion-alex").assertIsSelected()
        assertSame(items[1], choices.single())
        runOnIdle { active = 2 }
        onNodeWithText("Ada.md").assertIsSelected()
        onNodeWithTag("suggestion-alex").assertIsNotSelected()
        runOnIdle { active = -1 }
        onNodeWithText("Ada.md").assertIsNotSelected()
    }

    @Test fun retryAndScrollToControlledSelection() = runDesktopComposeUiTest(360, 390) {
        val rows = List(40) { CompletionItem("$it", "/$it", "Actions", CompletionAction.Custom("$it")) }
        var loading by mutableStateOf(true)
        var failed by mutableStateOf(true)
        var index by mutableIntStateOf(0)
        setContent {
            AuroraTheme(ThemeMode.AuroraLight, motion = AuroraMotion(normal = Duration.ZERO, fast = Duration.ZERO)) {
                AuroraChatSuggestions(rows, {}, selectedIndex = index, loading = loading, failed = failed,
                    onRetry = { failed = false })
            }
        }
        onNodeWithTag("suggestion-retry").assertDoesNotExist()
        runOnIdle { loading = false }
        onNodeWithTag("suggestion-retry").assertIsDisplayed().performClick()
        onNodeWithTag("suggestion-0").assertIsSelected()
        runOnIdle { index = rows.lastIndex }
        onNodeWithTag("suggestion-39").assertIsDisplayed().assertIsSelected()
    }

    @Test fun editorNavigatesInVisibleGroupOrder() = runDesktopComposeUiTest(510, 510) {
        val state = AgentChatState("grouped")
        val services = ChatServices(completions = listOf(CompletionSource(setOf('@')) { items }))
        setContent {
            AuroraTheme(ThemeMode.AuroraLight) {
                AuroraPromptComposer(state, { fail("Suggestion must not send") }, services = services)
            }
        }
        val input = onNodeWithTag("chat-input")
        input.performClick().performTextInput("@")
        mainClock.advanceTimeBy(420)
        input.performKeyInput { pressKey(Key.DirectionDown) }
        onNodeWithTag("suggestion-alex").assertIsSelected()
        input.performKeyInput { pressKey(Key.Enter) }
        onNodeWithTag("chat-suggestions").assertDoesNotExist()
        input.assertIsFocused()
        assertEquals("Alex ", state.draft.text)
    }

    @Test fun providerTimeoutAllowsRetryWithoutSending() = runDesktopComposeUiTest(460, 440) {
        val state = AgentChatState("retry")
        val queries = mutableListOf<CompletionQuery>()
        val source = CompletionSource(setOf('@')) { query ->
            queries += query
            // Expire the first request immediately, independent of the platform timeout scheduler.
            if (queries.size == 1) withTimeout(0L) { items } else items
        }
        setContent {
            AuroraTheme(ThemeMode.AuroraDark) {
                AuroraPromptComposer(state, { fail("Unexpected action: $it") }, services = ChatServices(listOf(source)))
            }
        }
        val input = onNodeWithTag("chat-input")
        input.performClick().performTextInput("@a")
        mainClock.advanceTimeBy(420)
        val retry = onNodeWithTag("suggestion-retry")
        retry.assertIsDisplayed()
        input.performKeyInput { pressKey(Key.Enter) }
        retry.assertIsDisplayed().performClick()
        mainClock.advanceTimeBy(420)
        assertEquals(2, queries.size)
        assertEquals(queries.first(), queries.last())
        input.performKeyInput { pressKey(Key.DirectionUp) }
        onNodeWithText("Ada.md").assertIsSelected()
        input.performKeyInput { pressKey(Key.Enter) }
        assertEquals("[Ada.md](ada.md) ", state.draft.text)
    }
}
