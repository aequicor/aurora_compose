@file:OptIn(androidx.compose.ui.test.ExperimentalTestApi::class)

package ru.aequicor.chat

import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toPixelMap
import androidx.compose.ui.test.*
import androidx.compose.ui.test.v2.runDesktopComposeUiTest
import kotlin.test.*
import kotlin.time.Duration
import ru.aequicor.uikit.chat.*
import ru.aequicor.uikit.theme.*
import ru.aequicor.uikit.tokens.AuroraMotion

class ReplyGrowthTest {
    @Test fun hostedReplyRevealsOnceEvenWhenStepsArriveLater() {
        for (dark in listOf(false, true)) for (reduced in listOf(false, true)) {
            runDesktopComposeUiTest(680, 520) {
                val question = UserMessage("question", ChatDraft("Check"))
                val turn = ChatTurn(ChatAttempt("test", 1), question.id, "answer")
                val snapshot = mutableStateOf(ChatSnapshot("test", listOf(question), turn = turn))
                val backdrop = if (dark) Color.White else Color.Black
                val mode = if (dark) ThemeMode.AuroraDark else ThemeMode.AuroraLight
                val motion = if (reduced) AuroraMotion(normal = Duration.ZERO) else AuroraMotion()
                setContent {
                    AuroraTheme(mode, motion = motion) {
                        val state = rememberHostedAgentChatState(snapshot.value) {}
                        AuroraAgentChat(state, {}, Modifier.fillMaxSize(), backdropColor = backdrop, slots = ChatSlots())
                    }
                }
                mainClock.autoAdvance = false
                fun publish(reply: AgentMessage) = runOnIdle {
                    snapshot.value = snapshot.value.copy(messages = listOf(question, reply),
                        turn = turn.takeIf { reply.status == ReplyStatus.Running })
                }
                fun checkFrame(name: String, complete: Boolean) {
                    val rect = onNodeWithTag("message-answer").fetchSemanticsNode().boundsInRoot
                    val pixels = captureToImage().toPixelMap()
                    val x = rect.left.toInt() + 24
                    fun painted(y: Int) = kotlin.math.abs(pixels[x, y].red - backdrop.red) > .65f
                    chatCapture("arrival-$mode-$reduced-$name")
                    assertTrue(painted(rect.top.toInt() + 2), "$name top, $mode")
                    assertEquals(complete, painted(rect.bottom.toInt() - 5), "$name bottom, $mode")
                }
                val running = AgentMessage("answer", status = ReplyStatus.Running)
                publish(running)
                mainClock.advanceTimeBy(420)
                checkFrame("waiting", reduced)
                val step = WorkStep("stage", "Check", WorkStatus.Running)
                publish(running.copy(steps = listOf(step)))
                mainClock.advanceTimeBy(160)
                checkFrame("working", reduced)
                mainClock.advanceTimeBy(500)
                checkFrame("revealed", true)
                publish(running.copy(status = ReplyStatus.Completed, text = "Done"))
                mainClock.advanceTimeBy(96)
                checkFrame("completed", true)
            }
        }
    }

    @Test fun aLargeSecondRevisionKeepsTheFirstRevealClock() = runDesktopComposeUiTest(860, 720) {
        val turn = ChatTurn(ChatAttempt("test", 1), "question", "answer")
        val state = AgentChatState(ChatSnapshot("test",
            listOf(UserMessage("question", ChatDraft("Check"))), turn = turn))
        setContent {
            AuroraTheme(ThemeMode.AuroraLight) {
                AuroraAgentChat(state, {}, Modifier.fillMaxSize(), backdropColor = Color.Black)
            }
        }
        mainClock.autoAdvance = false
        fun revision(i: Long, lines: Int) {
            val tool = ToolEvent("call", "Compile", WorkStatus.Running,
                ToolKind.Execute, listOf(ToolContent.Console("check", "log\n".repeat(lines))))
            val step = WorkStep("stage", "Check", WorkStatus.Running, listOf(tool))
            runOnIdle { state.receive(turn.attempt, i,
                AgentMessage("answer", steps = listOf(step), status = ReplyStatus.Running)) }
        }
        revision(1, 1)
        mainClock.advanceTimeBy(420)
        val rect = onNodeWithTag("message-answer").fetchSemanticsNode().boundsInRoot
        val x = rect.left.toInt() + 28
        val top = rect.top.toInt() + 6
        val bottom = rect.bottom.toInt() - 6
        fun checkEdges(revealed: Boolean) {
            val pixels = captureToImage().toPixelMap()
            assertTrue(pixels[x,top].red > .9f, "The leading edge disappeared")
            assertEquals(revealed, pixels[x,bottom].red > .9f, "The trailing edge skipped the reveal")
        }
        checkEdges(false)
        revision(2, 5000)
        mainClock.advanceTimeBy(80)
        checkEdges(false)
        mainClock.advanceTimeBy(580)
        checkEdges(true)
    }

    @Test fun mockStartsWithTheQuestionAndKeepsToolsClosedUntilClicked() = runDesktopComposeUiTest(860, 824) {
        showChat()
        scenario(20)
        onNodeWithTag("message-notes-result").assertDoesNotExist()
        val question = onNodeWithTag("message-question")
        val prompt = question.fetchSemanticsNode().boundsInRoot
        val x = prompt.center.x.toInt()
        val y = prompt.bottom.toInt() - 4
        val before = captureToImage().toPixelMap()[x, y]
        mainClock.autoAdvance = false
        onNodeWithTag("notes-play").performClick()
        mainClock.advanceTimeBy(64)
        assertEquals(prompt, question.fetchSemanticsNode().boundsInRoot)
        assertEquals(before, captureToImage().toPixelMap()[x, y])
        mainClock.advanceTimeBy(1236)
        onNodeWithTag("message-notes-result").assertIsDisplayed()
        val panel = onNodeWithTag("tool-output-index")
        panel.assertDoesNotExist()
        onNodeWithTag("tool-index").performClick()
        mainClock.advanceTimeBy(1200)
        panel.assertIsDisplayed()
        onNodeWithTag("tool-index").performClick()
        mainClock.advanceTimeBy(850)
        panel.assertDoesNotExist()
        mainClock.advanceTimeBy(2250)
        onNodeWithTag("tool-read-files").assertIsDisplayed()
        onNodeWithTag("tool-output-read-files").assertDoesNotExist()
    }

    @Test fun hiddenOutputCrossesTheLazyThresholdWithoutChangingTheSilhouette() {
        for (width in listOf(320, 860)) runDesktopComposeUiTest(width, 720) {
            val turn = ChatTurn(ChatAttempt("test", 1), "question", "answer")
            fun reply(lines: Int): AgentMessage {
                val block = ToolContent.Console("build", "completed\n".repeat(lines))
                val event = ToolEvent("build", "Build", WorkStatus.Running, ToolKind.Execute, listOf(block))
                return AgentMessage("answer", steps = listOf(WorkStep("stage", "Check", WorkStatus.Running,
                    listOf(event))), status = ReplyStatus.Running)
            }
            val state = AgentChatState(ChatSnapshot("test",
                listOf(UserMessage("question", ChatDraft("Check")), reply(1)), turn = turn))
            setContent {
                AuroraTheme(ThemeMode.AuroraLight) {
                    AuroraAgentChat(state, {}, Modifier.fillMaxSize(), backdropColor = Color.Black)
                }
            }
            mainClock.advanceTimeBy(600)
            val region = onNodeWithTag("message-answer").fetchSemanticsNode().boundsInRoot
            val tool = onNodeWithTag("tool-build")
            val header = tool.fetchSemanticsNode().boundsInRoot
            chatCapture("growth-$width-before")
            val before = captureToImage().toPixelMap()
            runOnIdle { state.receive(turn.attempt, 1, reply(10000)) }
            mainClock.advanceTimeBy(600)
            onNodeWithTag("tool-output-build").assertDoesNotExist()
            assertEquals(header, tool.fetchSemanticsNode().boundsInRoot)
            chatCapture("growth-$width-after")
            val after = captureToImage().toPixelMap()
            for (y in region.top.toInt() until region.bottom.toInt()) {
                for (x in region.left.toInt() until region.right.toInt()) {
                    if (x < region.left + 5 || x >= region.right - 5 || y < region.top + 5 || y >= region.bottom - 5)
                        assertTrue(kotlin.math.abs(before[x,y].red - after[x,y].red) < .05f, "$width at $x,$y")
                }
            }
        }
    }
}
