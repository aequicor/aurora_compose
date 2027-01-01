@file:OptIn(androidx.compose.ui.test.ExperimentalTestApi::class)

package ru.aequicor.chat

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.test.*
import androidx.compose.ui.test.v2.runDesktopComposeUiTest
import kotlin.test.*
import kotlin.time.Duration
import ru.aequicor.uikit.chat.*
import ru.aequicor.uikit.theme.*
import ru.aequicor.uikit.tokens.AuroraMotion
import ru.aequicor.uikit.tokens.AuroraStrings as S

class AgentChatInteractionTest {
    @Test fun secondaryClickQuotesOnlyTheSelectedTextAndEscapeReturnsFocus() =
        runDesktopComposeUiTest(840, 640) {
            val message = AgentMessage("one", "**First** second last", "12:00")
            val state = AgentChatState(ChatSnapshot("menu", messages = listOf(message)))
            setContent {
                AuroraTheme(ThemeMode.AuroraLight) {
                    AuroraAgentChat(state, {}, Modifier.fillMaxSize().background(Aurora.colors.chatBackdrop))
                }
            }
            val text = onNodeWithTag("message-text-one")
            text.performMouseInput {
                moveTo(Offset(1f, height / 2f))
                press()
                moveTo(Offset(31f, height / 2f))
                release()
            }
            waitForIdle()
            text.performMouseInput { rightClick(Offset(10f, height / 2f)) }
            onNodeWithTag("chat-action-menu").assertIsDisplayed()
            onNodeWithText(S.ChatCopySelection.ru).assertIsDisplayed()
            onNodeWithText(S.ChatQuote.ru).performClick()
            waitForIdle()
            val quote = state.draft.quotes.single()
            assertEquals(message.id, quote.sourceId)
            assertTrue(quote.text.startsWith("**Firs") && quote.text.endsWith("**") && !quote.text.contains("second"), quote.text)
            onNodeWithTag("chat-input").assertIsFocused()
            val button = onNodeWithTag("message-menu-one")
            button.requestFocus().performKeyInput { pressKey(Key.Enter) }
            onNodeWithTag("chat-action-menu").assertExists().performKeyInput { pressKey(Key.Escape) }
            onNodeWithTag("chat-action-menu").assertDoesNotExist()
            button.assertIsFocused()
        }

    @Test fun openingAndInterruptingHistoryNeverLosesTheReadingState() = runDesktopComposeUiTest(730, 710) {
        showChat()
        val bubble = onNodeWithTag("message-result")
        bubble.performMouseInput { moveTo(center) }
        mainClock.advanceTimeBy(910)
        waitForIdle()
        val initial = bubble.fetchSemanticsNode().size.height
        val toggle = onNodeWithTag("toggle-work-result")
        mainClock.autoAdvance = false
        toggle.performClick()
        mainClock.advanceTimeBy(80)
        val midway = bubble.fetchSemanticsNode().size.height
        assertTrue(midway > initial, "$initial → $midway")
        toggle.performClick()
        mainClock.advanceTimeBy(50)
        val reversed = bubble.fetchSemanticsNode().size.height
        assertTrue(reversed > initial)
        mainClock.autoAdvance = true
        waitForIdle()
        assertEquals(initial, bubble.fetchSemanticsNode().size.height)
        toggle.performClick()
        waitForIdle()
        assertTrue(bubble.fetchSemanticsNode().size.height > midway)
        onNodeWithTag("step-compile").assertExists()
    }

    @Test fun runningStepKeepsItsExplicitDisclosureThroughCompletion() = runDesktopComposeUiTest(820, 720) {
        val turn = ChatTurn(ChatAttempt("live", 7), "p", "r")
        val step = WorkStep("stage", "Step", WorkStatus.Completed, events = listOf(
            ToolEvent("tool", "Inspect", WorkStatus.Completed, content = listOf(ToolContent.Text("raw output"))),
            ToolEvent("two", "Test", WorkStatus.Completed),
        ))
        val reply = AgentMessage("r", status = ReplyStatus.Running, steps = listOf(step))
        val state = AgentChatState(ChatSnapshot("live", messages = listOf(reply), turn = turn))
        setContent {
            AuroraTheme(ThemeMode.AuroraDark, motion = AuroraMotion(
                fast = Duration.ZERO, normal = Duration.ZERO, slow = Duration.ZERO,
            )) { AuroraAgentChat(state, {}, Modifier.fillMaxSize().background(Aurora.colors.chatBackdrop)) }
        }
        onNodeWithTag("toggle-work-r").assertDoesNotExist()
        onNodeWithTag("step-stage").performClick()
        onNodeWithTag("tool-tool").performClick()
        onNodeWithText("raw output").assertIsDisplayed()
        runOnIdle { state.receive(turn.attempt, 0, reply.copy(text = "stream")) }
        onNodeWithText("raw output").assertIsDisplayed()
        onNodeWithTag("chat-input").performTextInput("next")
        runOnIdle { state.receive(turn.attempt, 1, reply.copy(text = "final", status = ReplyStatus.Completed)) }
        onNodeWithText("raw output").assertDoesNotExist()
        onNodeWithText("final").assertIsDisplayed()
        onNodeWithTag("message-r").performMouseInput { moveTo(center) }
        mainClock.advanceTimeBy(750)
        onNodeWithTag("toggle-work-r").performClick()
        onNodeWithText("raw output").assertIsDisplayed()
        assertEquals("next", state.draft.text)
    }

    @Test fun twoInstancesShareTheRequestButDifferentChatIdsRemainIndependent() = runDesktopComposeUiTest(880, 740) {
        val chat = AgentChatState("shared")
        val request = AgentRequest(RequestKey("source", "1"), listOf(ChatQuestion("text", "Folder")))
        chat.enqueue(request)
        val actions = mutableListOf<ChatAction>()
        setContent {
            AuroraTheme(ThemeMode.AuroraLight) {
                Row(Modifier.fillMaxSize()) {
                    repeat(2) {
                        AuroraAgentChat(chat, { actions += it }, Modifier.weight(1f).fillMaxHeight())
                    }
                }
            }
        }
        val fields = onAllNodesWithTag("question-answer")
        fields[0].performTextInput("reports")
        fields[1].assertTextContains("reports")
        val submit = onAllNodesWithTag("question-submit")
        submit[1].performClick()
        submit[0].assertIsNotEnabled()
        submit[1].assertIsNotEnabled()
        val action = assertIs<ChatAction.Submit>(actions.single())
        runOnIdle { chat.receipt(action.attempt, mapOf(action.answers.single().key to AnswerResult(RequestOutcome.Accepted))) }
        onAllNodesWithTag("question-answer").assertCountEquals(0)
        onAllNodesWithText("reports").assertCountEquals(2)
        assertTrue(AgentChatState("other").snapshot.messages.isEmpty())
    }
}
