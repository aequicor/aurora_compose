@file:OptIn(androidx.compose.ui.test.ExperimentalTestApi::class)

package ru.aequicor.chat

import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.test.*
import androidx.compose.ui.test.v2.runDesktopComposeUiTest
import kotlin.test.*
import ru.aequicor.uikit.chat.*
import ru.aequicor.uikit.theme.AuroraTheme
import ru.aequicor.uikit.theme.ThemeMode

class ChatHandoffTest {
    @Test fun aMissingSourceSupersedesThePreviousJumpBeforeTheNextFrame() =
        runDesktopComposeUiTest(720, 768) {
            val history = List(60) { AgentMessage("row-$it", "Сообщение $it") }
            val draft = ChatDraft("Вопрос")
                .quote(MessageReference("row-1", "Первая цитата"))
                .quote(MessageReference("deleted", "Вторая цитата"))
            val state = AgentChatState(ChatSnapshot("main", history, draft))
            val effects = mutableListOf<ChatAction>()
            setContent {
                AuroraTheme(ThemeMode.AuroraLight) {
                    AuroraAgentChat(state, { effects += it }, Modifier.fillMaxSize())
                }
            }
            val cards = onAllNodesWithTag("quote-card", useUnmergedTree = true)
                .fetchSemanticsNodes().sortedBy { it.boundsInRoot.top }
            assertEquals(2, cards.size)
            val first = cards[0].boundsInRoot.center
            val second = cards[1].boundsInRoot.center
            onNode(isRoot() and hasAnyDescendant(hasTestTag("agent-chat"))).performMouseInput {
                moveTo(first)
                press()
                release()
                moveTo(second, delayMillis = 0)
                press()
                release()
            }
            mainClock.advanceTimeBy(900)
            waitForIdle()
            assertEquals(ChatAction.OpenSource("main", "deleted"), effects.single())
            assertEquals(draft, state.draft)
            onNodeWithTag("message-row-59").assertIsDisplayed()
            onNodeWithTag("message-row-1").assertDoesNotExist()
        }

    @Test fun aRemovedOrDisabledSubagentStaysClosedWhenItReturns() {
        for (width in listOf(320, 1280)) runDesktopComposeUiTest(width, 804) {
            val child = ChatSubagent("review", "Редактор", WorkStatus.Completed,
                history = listOf(AgentMessage("same", "История редактора")))
            val step = WorkStep("check", "Проверка", WorkStatus.Completed, listOf(
                ToolEvent("call", "Сверка", WorkStatus.Completed, subagentId = child.id),
            ))
            val draft = ChatDraft("Оставить в чате")
            val parent = AgentChatState(ChatSnapshot("main", listOf(
                AgentMessage("same", "Основной ответ", steps = listOf(step)),
            ), draft, subagents = listOf(child)))
            val other = AgentChatState(ChatSnapshot("other", listOf(
                AgentMessage("same", "Другой разговор", steps = listOf(step)),
            ), ChatDraft("Второй черновик"), subagents = listOf(child)))
            var current by mutableStateOf(parent)
            val effects = mutableListOf<ChatAction>()
            setContent {
                AuroraTheme(ThemeMode.AuroraLight) {
                    AuroraAgentChat(current, { effects += it }, Modifier.fillMaxSize())
                }
            }
            fun settle() { mainClock.advanceTimeBy(900); waitForIdle() }
            val field = onNodeWithTag("chat-input")
            field.requestFocus().assertIsFocused()
            onNodeWithTag("message-same").performMouseInput { moveTo(center) }
            settle()
            onNodeWithTag("toggle-work-same").performClick()
            onNodeWithTag("step-check").assertDoesNotExist()
            settle()
            val open = onNodeWithTag("subagent-review")
            open.performClick()
            onNodeWithTag("subagent-back").assertIsDisplayed()
            field.assertDoesNotExist()
            runOnIdle { parent.updatePresentation(subagents = emptyList()) }
            settle()
            field.assertIsDisplayed()
            runOnIdle { parent.subagent(child) }
            settle()
            onNodeWithTag("subagent-back").assertDoesNotExist()
            open.performClick()
            runOnIdle { parent.capabilities(ChatCapabilities(showSubagents = false)) }
            settle()
            field.assertIsDisplayed()
            runOnIdle { parent.capabilities(ChatCapabilities()) }
            settle()
            open.performClick()
            runOnIdle { current = other }
            settle()
            onNodeWithTag("subagent-back").assertDoesNotExist()
            open.assertDoesNotExist()
            field.requestFocus().performKeyInput { pressKey(Key.Enter) }
            val sent = assertIs<ChatAction.Send>(effects.last())
            assertEquals("other", sent.turn.attempt.chatId)
            assertEquals("Второй черновик", sent.content.text)
            runOnIdle { current = parent }
            settle()
            field.assertIsDisplayed()
            assertEquals(draft, parent.draft)
            assertEquals(List(3) { ChatAction.OpenSubagent("main", child.id) }, effects.dropLast(1))
        }
    }

    @Test fun aQuoteRevealsAStoppedToolEvenWhenItsReplyFinishedOffscreen() {
        for (width in listOf(320, 1280)) runDesktopComposeUiTest(width, 768) {
            val step = WorkStep("check", "Проверка", WorkStatus.Completed, listOf(
                ToolEvent("unit", "Модули", WorkStatus.Completed, content = listOf(ToolContent.Text("Готово"))),
                ToolEvent("verify", "Клиент", WorkStatus.Completed, content = listOf(ToolContent.Text("Результат"))),
            ))
            val turn = ChatTurn(ChatAttempt("stream", 1), null, "live")
            val reply = AgentMessage("live", "Ответ", steps = listOf(step), status = ReplyStatus.Running)
            val history = List(60) { AgentMessage("older-$it", "Сообщение $it") }
            val draft = ChatDraft("Далее").quote(MessageReference(reply.id, "Результат",
                target = MessageTarget(MessagePart.Output, step.id, "verify"), format = OutputKind.Text))
            val state = AgentChatState(ChatSnapshot("stream", history + reply, draft, turn))
            val effects = mutableListOf<ChatAction>()
            setContent {
                AuroraTheme(ThemeMode.AuroraLight) {
                    AuroraAgentChat(state, { effects += it }, Modifier.fillMaxSize())
                }
            }
            fun settle() { mainClock.advanceTimeBy(900); waitForIdle() }
            settle()
            onNodeWithTag("message-live").assertIsDisplayed()
            val feed = onNodeWithTag("chat-feed")
            feed.performScrollToIndex(48)
            settle()
            onNodeWithTag("message-live").assertDoesNotExist()
            onNodeWithTag("chat-stop").performClick()
            assertEquals(ChatAction.Stop(turn.attempt), effects.single())
            runOnIdle {
                state.receive(turn.attempt, 1, AgentMessage(reply.id, status = ReplyStatus.Stopped))
                state.receive(turn.attempt, 2, reply)
            }
            settle()
            onNodeWithTag("message-live").assertDoesNotExist()
            repeat(2) {
                onNodeWithTag("quote-card", useUnmergedTree = true).performMouseInput { click(center) }
                settle()
                onNodeWithTag("tool-output-verify").assertIsDisplayed()
                onNodeWithTag("tool-output-unit").assertDoesNotExist()
                assertEquals(draft, state.draft)
                feed.performScrollToIndex(48)
                settle()
            }
            assertEquals(1, effects.size)
        }
    }
}
