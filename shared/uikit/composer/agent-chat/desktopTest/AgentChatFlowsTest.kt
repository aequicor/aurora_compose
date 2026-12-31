@file:OptIn(androidx.compose.ui.test.ExperimentalTestApi::class)

package ru.aequicor.chat

import androidx.compose.foundation.layout.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.test.*
import androidx.compose.ui.test.v2.runDesktopComposeUiTest
import androidx.compose.ui.text.TextRange
import kotlin.test.*
import ru.aequicor.uikit.chat.*
import ru.aequicor.uikit.gallery.GalleryCatalog
import ru.aequicor.uikit.theme.*
import ru.aequicor.uikit.tokens.AuroraStrings as S

internal fun DesktopComposeUiTest.scenario(index: Int) {
    onNodeWithTag("preview-state").performClick()
    waitForIdle()
    val item = onNodeWithTag("preview-state-option-$index")
    item.performScrollTo().performClick()
    waitForIdle()
}

internal fun DesktopComposeUiTest.showChat(mode: ThemeMode = ThemeMode.AuroraLight) {
    val entry = GalleryCatalog.requireById("agent-chat")
    setContent { AuroraTheme(mode) { entry.content() } }
    waitForIdle()
}

class AgentChatFlowsTest {
    @Test fun everyDemoScenarioOpensInPlace() {
        for (width in listOf(320, 780)) {
            runDesktopComposeUiTest(width = width, height = 640) {
                showChat()
                val selector = onNodeWithTag("preview-state")
                val start = selector.fetchSemanticsNode().boundsInRoot
                for (index in 0..20) {
                    if (index > 0) scenario(index)
                    assertEquals(start, selector.fetchSemanticsNode().boundsInRoot)
                    onNodeWithTag("chat-input").assertIsDisplayed()
                    if (index in 5..8) onNodeWithTag("chat-request").assertIsDisplayed()
                    if (index == 3) onNodeWithTag("quote-card").assertIsDisplayed()
                    chatCapture("demo-$width-$index")
                }
            }
        }
    }

    @Test fun oneAnswerSetThenSeparatePermission() = runDesktopComposeUiTest(width = 760, height = 760) {
        showChat()
        scenario(5)
        onNodeWithTag("question-skip").assertDoesNotExist()
        onNodeWithTag("answer-option-0").performClick()
        onNodeWithTag("answer-option-2").performClick()
        onNodeWithTag("question-next").performClick()
        onNodeWithTag("question-answer").performTextInput("reports")
        onNodeWithTag("question-back").performClick()
        onNodeWithTag("answer-option-0").assertIsSelected()
        onNodeWithTag("answer-option-2").assertIsSelected()
        onNodeWithTag("question-next").performClick()
        onNodeWithTag("question-answer").assertTextContains("reports")
        onNodeWithTag("question-next").performClick()
        onNodeWithTag("chat-input").performTextInput("next draft")
        onNodeWithTag("question-skip").performClick()
        onNodeWithTag("question-submit").performClick()
        mainClock.advanceTimeBy(520)
        onNodeWithTag("decision-deny").performClick()
        // The length of the localized mock transcript changes its completion time.
        mainClock.advanceTimeUntil(timeoutMillis = 30_000) {
            onAllNodesWithTag("chat-send").fetchSemanticsNodes().isNotEmpty()
        }
        onNodeWithTag("chat-input").assertTextContains("next draft")
        onNodeWithTag("chat-send").assertIsEnabled()
        onNodeWithTag("chat-request").assertDoesNotExist()
        chatCapture("after-permission")
    }

    @Test fun partialAndUnconfirmedResultsHaveDifferentActions() = runDesktopComposeUiTest(width = 600, height = 700) {
        showChat()
        scenario(7)
        onNodeWithTag("question-answer").performTextReplacement("folder")
        onNodeWithTag("question-submit").assertIsEnabled().performClick()
        mainClock.advanceTimeBy(3500)
        onNodeWithTag("chat-request").assertDoesNotExist()
        scenario(8)
        onNodeWithTag("question-submit").assertIsNotEnabled()
        onNodeWithTag("check-answer").performClick()
        mainClock.advanceTimeBy(3500)
        onNodeWithTag("chat-request").assertDoesNotExist()
    }

    @Test fun formattedDraftWithQuotesHasRealGeometryAndAtomicUndo() =
        runDesktopComposeUiTest(width = 640, height = 670) {
            val state = AgentChatState("edit")
            val draft = ChatDraft("**first**\n`last`", selection = TextRange(10))
                .quote(MessageReference("source", "Quoted sentence."))
            state.editDraft(draft)
            setContent { AuroraTheme(ThemeMode.AuroraLight) { AuroraAgentChat(state, {}, Modifier.fillMaxSize()) } }
            waitForIdle()
            val field = onNodeWithTag("chat-input")
            val card = onNodeWithTag("quote-card")
            chatCapture("mixed-draft")
            val textBounds = field.fetchSemanticsNode().boundsInRoot
            val quoteBounds = card.fetchSemanticsNode().boundsInRoot
            assertTrue(quoteBounds.top >= textBounds.top + 15, "$textBounds $quoteBounds")
            assertTrue(quoteBounds.bottom <= textBounds.bottom - 15, "$textBounds $quoteBounds")
            field.performSemanticsAction(androidx.compose.ui.semantics.SemanticsActions.RequestFocus)
            runOnIdle { state.editDraft(draft.copy(selection = TextRange(11))) }
            field.performKeyInput { pressKey(Key.Backspace) }
            waitForIdle()
            assertEquals("**first**\n`last`", state.draft.text)
            field.performKeyInput { withKeyDown(Key.CtrlLeft) { pressKey(Key.Z) } }
            waitForIdle()
            assertEquals(draft.text, state.draft.text)
            assertEquals(1, state.draft.quotes.size)
            card.assertIsDisplayed()
        }

    @Test fun closeAndRestoreNestedHistory() = runDesktopComposeUiTest(width = 740, height = 720) {
        showChat()
        onNodeWithTag("message-result").performMouseInput { moveTo(center) }
        mainClock.advanceTimeBy(850)
        onNodeWithTag("toggle-work-result").performClick()
        onNodeWithTag("step-tests").performClick()
        onNodeWithTag("tool-inspect").performClick()
        onNodeWithText(S.ChatDemoDetails.ru).assertIsDisplayed()
        chatCapture("expanded-work")
        onNodeWithTag("message-result").performMouseInput { moveTo(center) }
        mainClock.advanceTimeBy(850)
        onNodeWithTag("toggle-work-result").performClick()
        onNodeWithTag("tool-inspect").assertDoesNotExist()
        onNodeWithTag("message-result").performMouseInput { moveTo(center) }
        mainClock.advanceTimeBy(850)
        onNodeWithTag("toggle-work-result").performClick()
        onNodeWithText(S.ChatDemoDetails.ru).assertIsDisplayed()
        onNodeWithTag("subagent-inspector").performClick()
        onNodeWithTag("subagent-back").assertIsDisplayed().performClick()
        onNodeWithText(S.ChatDemoDetails.ru).assertIsDisplayed()
    }

    @Test fun autocompleteDoesNotSendOnEnter() = runDesktopComposeUiTest(width = 620, height = 650) {
        showChat()
        scenario(1)
        val input = onNodeWithTag("chat-input")
        input.performClick().performTextInput("@rea")
        mainClock.advanceTimeBy(420)
        onNodeWithTag("suggestion-readme").assertIsDisplayed()
        input.performKeyInput { pressKey(Key.Enter) }
        waitForIdle()
        onNodeWithTag("chat-send").assertIsEnabled()
        onNodeWithTag("chat-suggestions").assertDoesNotExist()
        input.performTextInput("#unknown")
        mainClock.advanceTimeBy(410)
        onNodeWithText(S.ChatNoMatches.ru).assertExists()
        input.performKeyInput { pressKey(Key.Enter) }
        onNodeWithTag("chat-send").assertIsEnabled()
        input.performKeyInput { pressKey(Key.Escape) }
        onNodeWithTag("chat-suggestions").assertDoesNotExist()
    }
}
