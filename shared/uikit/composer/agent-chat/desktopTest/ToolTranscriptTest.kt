@file:OptIn(androidx.compose.ui.test.ExperimentalTestApi::class)

package ru.aequicor.chat

import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.asSkiaBitmap
import androidx.compose.ui.test.*
import androidx.compose.ui.test.v2.runDesktopComposeUiTest
import java.io.File
import kotlin.math.abs
import kotlin.test.*
import org.jetbrains.skia.Image
import ru.aequicor.uikit.chat.*
import ru.aequicor.uikit.theme.*

class ToolTranscriptTest {
    @Test fun longActiveResultStaysAnchoredAndClosesWithTheReply() = runDesktopComposeUiTest(780, 720) {
        val turn = ChatTurn(ChatAttempt("long", 1), "prompt", "agent")
        val console = ToolContent.Console("gradle check", (1..100_000).joinToString("\n") { "Log $it" })
        val event = ToolEvent("run", "Build", WorkStatus.Running, ToolKind.Execute, listOf(console))
        val step = WorkStep("step", "Testing", WorkStatus.Running, listOf(event))
        val message = AgentMessage("agent", steps = listOf(step), status = ReplyStatus.Running)
        val history = List(14) { AgentMessage("previous-$it", "Previous message $it") }
        val state = AgentChatState(ChatSnapshot("long", history + message, turn = turn))
        setContent {
            AuroraTheme(ThemeMode.AuroraLight) { AuroraAgentChat(state, {}, Modifier.fillMaxSize()) }
        }
        fun settle() { mainClock.advanceTimeBy(700); waitForIdle() }
        fun capture(label: String) {
            val dir = File("build/visual-check").apply { mkdirs() }
            Image.makeFromBitmap(captureToImage().asSkiaBitmap()).use {
                image -> checkNotNull(image.encodeToData()).use { dir.resolve("long-chat-$label.png").writeBytes(it.bytes) }
            }
        }
        settle()
        val heading = onNodeWithTag("tool-run")
        val top = heading.fetchSemanticsNode().boundsInRoot.top
        capture("closed")
        heading.performClick()
        settle()
        capture("opened")
        val after = heading.fetchSemanticsNode().boundsInRoot.top
        assertTrue(abs(after - top) <= 1f, "Header moved $top -> $after")
        onNodeWithText("Log 100000", substring = true).assertDoesNotExist()
        val feed = onNodeWithTag("chat-feed")
        feed.performScrollToIndex(1200)
        settle()
        heading.assertDoesNotExist()
        capture("middle")
        val inView = hasText("Log ", substring = true)
        assertTrue(onAllNodes(inView).fetchSemanticsNodes().size in 1..10)
        runOnIdle {
            state.receive(turn.attempt, 1, message.copy(steps = listOf(step.copy(events =
                listOf(event.copy(content = listOf(console.appendOutput("\nNew line"))))))))
        }
        settle()
        heading.assertDoesNotExist()
        runOnIdle { state.receive(turn.attempt, 2, message.copy(text = "Finished", status = ReplyStatus.Completed)) }
        settle()
        onNodeWithTag("tool-run").assertDoesNotExist()
        onAllNodes(inView).assertCountEquals(0)
        onNodeWithText("Finished").assertIsDisplayed()
    }
}
