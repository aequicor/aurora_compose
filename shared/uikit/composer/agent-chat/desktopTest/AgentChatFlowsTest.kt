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
import ru.aequicor.uikit.tokens.GalleryLanguage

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
    @Test fun twoThoughtsKeepTheirSummaryAndFoldTogether() = runDesktopComposeUiTest(920, 840) {
        showChat()
        onNodeWithTag("preview-state").performClick()
        val option = onNodeWithTag("preview-state-option-22").performScrollTo()
        mainClock.autoAdvance = false
        option.performClick()
        val layout = onNodeWithTag("tool-preview-layout")
        val themes = onNodeWithTag("tool-preview-themes")
        val result = S.ChatThinkingSummary.resolve(GalleryLanguage.Russian)
        val summary = onNodeWithText(result, useUnmergedTree = true)
        val answer = onNodeWithTag("message-text-result", useUnmergedTree = true)
        fun settle(ms: Long) { mainClock.advanceTimeBy(ms); waitForIdle() }
        settle(1200)
        onNodeWithText(S.ChatThinkingLayout.ru, useUnmergedTree = true).assertIsDisplayed()
        onNodeWithTag("request-dots", useUnmergedTree = true).assertIsDisplayed()
        onNodeWithText(S.StreamingRequestTitle.ru, useUnmergedTree = true).assertDoesNotExist()
        onNodeWithText("1 " + S.ChatCallOne.ru, useUnmergedTree = true).assertDoesNotExist()
        chatCapture("double-first")
        layout.assertIsDisplayed()
        summary.assertDoesNotExist()
        themes.assertDoesNotExist()
        answer.assertDoesNotExist()
        fun awaitNode(matcher: SemanticsMatcher) = mainClock.advanceTimeUntil(10_000) {
            onAllNodes(matcher, useUnmergedTree = true).fetchSemanticsNodes().isNotEmpty()
        }
        awaitNode(hasText(result))
        themes.assertDoesNotExist()
        awaitNode(hasTestTag("tool-preview-themes"))
        settle(900)
        answer.assertDoesNotExist()
        chatCapture("double-live")
        fun checkOrder(active: Boolean) {
            onNodeWithTag("step-layout").assertDoesNotExist()
            val stage = onNodeWithTag("step-themes")
            val dots = onNodeWithTag("request-dots", useUnmergedTree = true)
            if (active) {
                stage.assertIsDisplayed()
                onNodeWithText(S.ChatThinkingThemes.ru, useUnmergedTree = true).assertIsDisplayed()
                dots.assertIsDisplayed()
            } else {
                stage.assertDoesNotExist()
                dots.assertDoesNotExist()
            }
            assertTrue(layout.fetchSemanticsNode().boundsInRoot.bottom <= summary.fetchSemanticsNode().boundsInRoot.top)
            assertTrue(summary.fetchSemanticsNode().boundsInRoot.bottom <= themes.fetchSemanticsNode().boundsInRoot.top)
        }
        checkOrder(active = true)
        awaitNode(hasTestTag("message-text-result"))
        checkOrder(active = true)
        onNodeWithTag("toggle-work-result").assertDoesNotExist()
        awaitNode(hasTestTag("chat-send"))
        settle(700)
        mainClock.autoAdvance = true
        answer.assertIsDisplayed()
        layout.assertDoesNotExist()
        summary.assertDoesNotExist()
        themes.assertDoesNotExist()
        chatCapture("double-final")
        onNodeWithTag("message-result").performMouseInput { moveTo(center) }
        settle(900)
        val history = onNodeWithTag("toggle-work-result")
        history.performClick()
        settle(500)
        checkOrder(active = false)
        chatCapture("double-history")
        onNodeWithTag("tool-layout").performClick()
        onNodeWithTag("tool-output-layout").assertIsDisplayed()
        themes.assertIsDisplayed()
        onNodeWithTag("tool-themes").performClick()
        onNodeWithTag("tool-output-themes").assertIsDisplayed()
        onNodeWithTag("tool-output-layout").assertIsDisplayed()
        summary.assertIsDisplayed()
        answer.assertIsDisplayed()
        chatCapture("double-expanded")
        history.performClick()
        settle(600)
        summary.assertDoesNotExist()
        answer.assertIsDisplayed()
    }

    @Test fun streamFoldsReasoningWithoutSteps() = runDesktopComposeUiTest(920, 740) {
        showChat()
        scenario(19)
        mainClock.advanceTimeBy(1200)
        onNodeWithTag("tool-preview-thinking").assertIsDisplayed()
        onNodeWithTag("toggle-work-result").assertDoesNotExist()
        chatCapture("stream-live")
        mainClock.advanceTimeUntil(timeoutMillis = 20_000) {
            onAllNodesWithTag("chat-send").fetchSemanticsNodes().isNotEmpty()
        }
        mainClock.advanceTimeBy(700)
        val answer = onNodeWithTag("message-text-result", useUnmergedTree = true)
        answer.assertIsDisplayed()
        onNodeWithTag("stream-toggle").assertDoesNotExist()
        chatCapture("stream-final")
        val bubble = onNodeWithTag("message-result")
        bubble.performMouseInput { moveTo(center) }
        mainClock.advanceTimeBy(900)
        val header = onNodeWithTag("toggle-work-result")
        header.assertIsDisplayed()
        onNodeWithText("Ход работы", useUnmergedTree = true).assertIsDisplayed()
        chatCapture("stream-hover")
        header.performMouseInput { moveTo(center); click() }
        mainClock.advanceTimeBy(500)
        onNodeWithTag("stream-toggle").performClick()
        mainClock.advanceTimeBy(500)
        onNodeWithTag("tool-output-thinking").assertIsDisplayed()
        answer.assertIsDisplayed()
        chatCapture("stream-open")
        header.performClick()
        mainClock.advanceTimeBy(500)
        onNodeWithTag("tool-output-thinking").assertDoesNotExist()
        answer.assertIsDisplayed()
    }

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
        onNodeWithText("Ход работы · 1 этап").assertIsDisplayed()
        onNodeWithTag("step-compile").performClick()
        val rows = listOf("compile", "test", "inspect", "plan-thought").map {
            onNodeWithTag("tool-$it").assertIsDisplayed().fetchSemanticsNode().boundsInRoot
        }
        assertTrue(rows.zipWithNext().all { (before, after) -> before.bottom <= after.top })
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
