@file:OptIn(androidx.compose.ui.test.ExperimentalTestApi::class)

package ru.aequicor.chat

import androidx.compose.foundation.layout.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asSkiaBitmap
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.*
import androidx.compose.ui.test.v2.runDesktopComposeUiTest
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import java.io.File
import kotlin.test.*
import kotlin.time.Duration
import org.jetbrains.skia.Image
import ru.aequicor.uikit.chat.*
import ru.aequicor.uikit.motion.LocalMotionProbe
import ru.aequicor.uikit.motion.MotionProbe
import ru.aequicor.uikit.theme.*
import ru.aequicor.uikit.tokens.AuroraMotion

class ChatTailVisualTest {
    @Test fun tailScrollSlowsDownAtTheLastMessage() = runDesktopComposeUiTest(640, 540) {
        val history = List(70) { AgentMessage("line$it", "Line $it") }
        val state = AgentChatState(ChatSnapshot("speed", history))
        setContent { AuroraTheme(ThemeMode.AuroraLight) { AuroraAgentChat(state, {}) } }
        val feed = onNodeWithTag("chat-feed")
        val tail = onNodeWithTag("chat-tail")
        val last = history.lastIndex
        fun top(index: Int) = onNodeWithTag("message-line$index").fetchSemanticsNode().positionInRoot.y
        val end = top(last)
        val pitch = end - top(last - 1)
        // Recover physical distance from any visible row. Lazy semantics use synthetic units.
        val rows = onAllNodes(SemanticsMatcher("numbered message") {
            it.config.getOrElse(SemanticsProperties.TestTag) { "" }.startsWith("message-line")
        })
        fun remaining(): Float {
            val row = rows.fetchSemanticsNodes().first()
            val index = row.config[SemanticsProperties.TestTag].removePrefix("message-line").toInt()
            return (last - index) * pitch + row.positionInRoot.y - end
        }
        mainClock.autoAdvance = false
        for (distance in listOf(4, 18, 48)) {
            feed.performScrollToIndex(distance)
            mainClock.advanceTimeBy(300)
            val samples = mutableListOf(remaining())
            tail.performClick()
            repeat(48) {
                mainClock.advanceTimeByFrame()
                samples += remaining()
            }
            System.getenv("BUBBLE_PASS")?.let { pass ->
                val dir = File("build/visual-gate/working-bubble").apply { mkdirs() }
                dir.resolve("pass-$pass-scroll-$distance.tsv").writeText(
                    samples.mapIndexed { i, px -> "${i * 16}\t$px" }.joinToString("\n")
                )
            }
            assertEquals(0f, samples.last(), 1f)
            assertTrue(samples.zipWithNext().all { (a, b) -> b <= a + 1f }, samples.toString())
            // The old scroll covered about 71% in 80 ms. Leave time for a gentle finish.
            assertTrue(samples[5] / samples.first() in 0.35f..0.55f, samples.toString())
            val early = samples[5] - samples[9]
            val middle = samples[9] - samples[13]
            val late = samples[13] - samples[17]
            assertTrue(early > middle && middle > late && late > 0f, samples.toString())
            assertTrue(samples.last { it > 0f } <= 2f, samples.toString())
        }
    }

    @Test fun runningReplyCanBeFollowedOrInterrupted() = runDesktopComposeUiTest(640, 540) {
        val history = List(60) { AgentMessage("row$it", "Line $it") }
        val reply = AgentMessage("latest", "Working", status = ReplyStatus.Running)
        val turn = ChatTurn(ChatAttempt("scroll", 1), null, reply.id)
        val state = AgentChatState(ChatSnapshot("scroll", history + reply, turn = turn))
        var reduced by mutableStateOf(false)
        setContent {
            val motion = if (reduced) AuroraMotion(normal = Duration.ZERO, fast = Duration.ZERO) else AuroraMotion()
            AuroraTheme(ThemeMode.AuroraLight, motion = motion) { AuroraAgentChat(state, {}) }
        }
        val feed = onNodeWithTag("chat-feed")
        val tail = onNodeWithTag("chat-tail")
        fun position() = feed.fetchSemanticsNode().config[SemanticsProperties.VerticalScrollAxisRange].value()
        mainClock.autoAdvance = false
        feed.performScrollToIndex(24)
        mainClock.advanceTimeBy(320)
        val start = position()
        tail.performMouseInput { click() }
        mainClock.advanceTimeBy(64)
        val moving = position()
        assertTrue(moving > 0f && moving < start, "$start → $moving")
        runOnIdle { state.receive(turn.attempt, 0, reply.copy(text = "New text")) }
        mainClock.advanceTimeBy(64)
        assertTrue(position() > 0f && position() < moving)
        feed.performTouchInput {
            down(center)
            moveBy(Offset(0f, 120f))
            advanceEventTime(200)
            up()
        }
        mainClock.advanceTimeBy(1200)
        tail.assertIsDisplayed()
        assertTrue(position() > 0f)
        runOnIdle { reduced = true }
        mainClock.advanceTimeByFrame()
        tail.performClick()
        mainClock.advanceTimeByFrame()
        assertEquals(0f, position())
        onNodeWithTag("message-latest").assertIsDisplayed()
    }

    @Test fun resizingAndMirroringUseTheAvailableGutter() = runDesktopComposeUiTest(940, 580) {
        val state = AgentChatState(ChatSnapshot("resize", List(28) { AgentMessage("m$it", "Line $it") }))
        var width by mutableStateOf(878)
        var direction by mutableStateOf(LayoutDirection.Ltr)
        setContent {
            CompositionLocalProvider(LocalLayoutDirection provides direction) {
                AuroraTheme(ThemeMode.AuroraLight) {
                    Box(Modifier.width(width.dp).fillMaxHeight()) {
                        AuroraAgentChat(state, {})
                    }
                }
            }
        }
        onNodeWithTag("chat-feed").performScrollToIndex(12)
        fun bounds(tag: String) = onNodeWithTag(tag).fetchSemanticsNode().boundsInRoot
        for (layout in LayoutDirection.entries) for (size in listOf(878, 880, 940, 320)) {
            runOnIdle { direction = layout; width = size }
            mainClock.advanceTimeBy(420)
            val tail = bounds("chat-tail")
            val panel = bounds("chat-composer")
            val chat = bounds("agent-chat")
            when {
                size < 880 -> {
                    assertEquals(panel.center.x, tail.center.x, 1f)
                    assertTrue(tail.bottom < panel.top)
                }
                layout == LayoutDirection.Ltr -> {
                    assertEquals(12f, chat.right - tail.right, 1f)
                    assertTrue(tail.left >= panel.right + 8f)
                }
                else -> {
                    assertEquals(12f, tail.left - chat.left, 1f)
                    assertTrue(tail.right <= panel.left - 8f)
                }
            }
        }
        onNodeWithTag("chat-tail").performTouchInput { click() }
        mainClock.advanceTimeBy(400)
        onNodeWithTag("chat-tail").assertDoesNotExist()
        onNodeWithTag("message-m27").assertIsDisplayed()
    }

    @Test fun returnFromHistory() {
        val pass = System.getenv("BUBBLE_PASS")
        val out = File("build/visual-gate/working-bubble")
        for (width in listOf(1280, 320)) for (theme in ThemeMode.entries) runDesktopComposeUiTest(width, 620) {
            val history = List(39) { AgentMessage("m$it", "Сообщение №$it") }
            val reply = AgentMessage("m39", "Сообщение №39", status = ReplyStatus.Running)
            val turn = ChatTurn(ChatAttempt("history", 1), null, reply.id)
            val state = AgentChatState(ChatSnapshot("history", history + reply, turn = turn))
            val probe = MotionProbe()
            fun sample(key: String) = runOnIdle { probe.read("working-bubble")!!.getValue(key) }
            setContent {
                CompositionLocalProvider(LocalDensity provides Density(1f, 1f), LocalMotionProbe provides probe) {
                    AuroraTheme(theme) {
                        AuroraAgentChat(state, {}, Modifier.fillMaxSize(), backdropColor = if (theme.isDark) Color.Black else Color.White)
                    }
                }
            }
            val tail = onNodeWithTag("chat-tail")
            val feed = onNodeWithTag("chat-feed")
            tail.assertDoesNotExist()
            mainClock.autoAdvance = false
            feed.performMouseInput { moveTo(Offset(2f, 4f)) }
            feed.performScrollToIndex(18)
            fun capture(name: String, elapsed: Long = 640) {
                mainClock.advanceTimeBy(elapsed)
                waitForIdle()
                val rect = tail.assertIsDisplayed().fetchSemanticsNode().boundsInRoot
                val field = onNodeWithTag("chat-composer").fetchSemanticsNode().boundsInRoot
                if (width == 320) {
                    assertTrue(rect.bottom <= field.top)
                    assertEquals(field.center.x, rect.center.x, 1f)
                } else assertTrue(rect.left > field.right && rect.center.y in field.top..field.bottom)
                if (pass != null) {
                    out.mkdirs()
                    val base = "pass-$pass-$width-$theme-$name"
                    Image.makeFromBitmap(captureToImage().asSkiaBitmap()).use { image ->
                        checkNotNull(image.encodeToData()).use { out.resolve("$base.png").writeBytes(it.bytes) }
                    }
                    out.resolve("$base.txt").writeText("${rect.center.x} ${rect.center.y}")
                }
            }
            capture("open")
            assertEquals(0f, sample("hover"))
            val phase = sample("phase")
            mainClock.advanceTimeBy(96)
            assertNotEquals(phase, sample("phase"))
            tail.performMouseInput { moveTo(center) }
            capture("share")
            assertEquals(1f, sample("hover"))
            feed.performMouseInput { moveTo(Offset(2f, 4f)) }
            mainClock.advanceTimeBy(240)
            assertEquals(0f, sample("hover"))
            val bounds = tail.fetchSemanticsNode().boundsInRoot
            runOnIdle { state.receive(turn.attempt, 0, reply.copy(status = ReplyStatus.Completed)) }
            mainClock.advanceTimeByFrame()
            assertEquals(1f, sample("hover"))
            assertEquals(0f, sample("phase"))
            capture("finished")
            assertEquals(1f, sample("hover"))
            assertEquals(0f, sample("phase"))
            assertEquals(bounds, tail.fetchSemanticsNode().boundsInRoot)
            tail.performTouchInput { click() }
            capture("scrolling", 80)
            mainClock.advanceTimeBy(720)
            waitForIdle()
            tail.assertDoesNotExist()
            onNodeWithTag("message-m39").assertIsDisplayed()
        }
    }
}
