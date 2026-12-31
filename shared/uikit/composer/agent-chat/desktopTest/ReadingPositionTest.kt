@file:OptIn(androidx.compose.ui.test.ExperimentalTestApi::class)

package ru.aequicor.chat

import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.*
import androidx.compose.ui.test.v2.runDesktopComposeUiTest
import kotlin.math.abs
import kotlin.test.*
import ru.aequicor.uikit.chat.*
import ru.aequicor.uikit.theme.*

class ReadingPositionTest {
    @Test fun readerKeepsTheSameLineWhenAnotherTurnStreamsAndTheControlsGrow() {
        for (width in listOf(320, 904)) runDesktopComposeUiTest(width, 804) {
            val steps = listOf(WorkStep("report", "Проверка", WorkStatus.Completed, listOf(
                ToolEvent("review", "Проверяю текст", WorkStatus.Completed, subagentId = "reviewer"),
            )))
            val turn = ChatTurn(ChatAttempt("reader", 4), "prompt", "new")
            val live = AgentMessage("new", "Собираю результаты", status = ReplyStatus.Running)
            val history = List(32) {
                AgentMessage("row$it", "Сообщение №$it. Положение этой строки важно.", "10:24",
                    steps = if (it == 13) steps else emptyList())
            }
            val snapshot = ChatSnapshot("reader", history + live, turn = turn, settings = ChatSettings(
                ChatConfiguration("studio", "aurora", "Обычный"),
                listOf(ChatEngine("studio", "AI Studio", listOf(ChatModel("aurora", "Aurora", listOf("Обычный"))))),
            ), subagents = listOf(ChatSubagent("reviewer", "Редактор", WorkStatus.Completed,
                history = listOf(AgentMessage("child", "Выводы редактора.")))))
            val state = AgentChatState(snapshot)
            val effects = mutableListOf<ChatAction>()
            var palette by mutableStateOf(AuroraPalette.Monochrome)
            setContent {
                AuroraTheme(ThemeMode.AuroraLight, palette = palette) {
                    AuroraAgentChat(state, { effects += it }, Modifier.fillMaxSize())
                }
            }
            val feed = onNodeWithTag("chat-feed")
            val input = onNodeWithTag("chat-input")
            val row = onNodeWithTag("message-row13")
            val bar = onNodeWithTag("chat-settings")
            fun settle() { mainClock.advanceTimeBy(620); waitForIdle() }
            fun top(tag: String) = onNodeWithTag(tag).fetchSemanticsNode().boundsInRoot.top
            fun sameRow(tag: String, y: Float, change: String) {
                settle()
                val next = top(tag)
                assertTrue(abs(next-y) <= 1, "$width dp $change $tag: $y → $next")
            }
            settle()
            val header = bar.fetchSemanticsNode().boundsInRoot
            feed.performScrollToIndex(16)
            settle()
            onNodeWithTag("chat-tail").assertIsDisplayed()
            row.performMouseInput { moveTo(center) }
            mainClock.advanceTimeBy(880)
            onNodeWithTag("toggle-work-row13").performClick()
            onNodeWithTag("step-report").assertDoesNotExist()
            settle()
            onNodeWithTag("subagent-reviewer").assertIsDisplayed()
            val marker = top("message-row13")
            onNodeWithTag("subagent-reviewer").performClick()
            onNodeWithTag("message-child").assertIsDisplayed()
            onNodeWithTag("subagent-back").performClick()
            sameRow("message-row13", marker, "child")
            onNodeWithTag("subagent-reviewer").assertIsDisplayed()
            feed.performScrollToIndex(10)
            settle()
            // Choose a completely visible, stable line near the top of the reading area.
            val visible = history.mapNotNull { message ->
                val tag = "message-${message.id}"
                val rect = onAllNodesWithTag(tag).fetchSemanticsNodes().firstOrNull()?.boundsInRoot
                if (rect != null && rect.top in 90f..280f) tag to rect.top else null
            }.minBy { it.second }
            val (tag, y) = visible
            runOnIdle { state.receive(turn.attempt, 0, live.copy(text = "Готово\n".repeat(60))) }
            sameRow(tag, y, "stream")
            input.performClick().performTextInput("Следующий вопрос\nЕщё одна строка")
            sameRow(tag, y, "input")
            runOnIdle { state.addQuote(MessageReference("row13", "Цитата")) }
            sameRow(tag, y, "quote")
            val question = AgentRequest(RequestKey("agent", "where"), listOf(ChatQuestion("folder", "Папка")))
            runOnIdle { state.enqueue(question) }
            sameRow(tag, y, "question")
            onNodeWithTag("question-answer").performClick().performTextInput("reports")
            onNodeWithTag("question-submit").performClick()
            val answer = effects.filterIsInstance<ChatAction.Submit>().single()
            runOnIdle { state.receipt(answer.attempt, mapOf(answer.answers.single().key to AnswerResult(RequestOutcome.Accepted))) }
            sameRow(tag, y, "receipt")
            runOnIdle {
                palette = AuroraPalette.Classic
                state.receive(turn.attempt, 1, live.copy(text = "Всё готово.", status = ReplyStatus.Completed))
            }
            sameRow(tag, y, "finish")
            assertEquals(header, bar.fetchSemanticsNode().boundsInRoot)
            assertEquals(1, state.draft.quotes.size)
            assertTrue(state.draft.text.startsWith("Следующий вопрос"))
            chatCapture("reading-$width")
            onNodeWithTag("chat-tail").performClick()
            settle()
            onNodeWithTag("chat-tail").assertDoesNotExist()
            val newest = onNodeWithTag("message-new").assertIsDisplayed().fetchSemanticsNode().boundsInRoot
            assertTrue(newest.bottom < top("chat-composer"))
        }
    }
}
