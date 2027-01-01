@file:OptIn(androidx.compose.ui.test.ExperimentalTestApi::class)

package ru.aequicor.chat

import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toPixelMap
import androidx.compose.ui.test.*
import androidx.compose.ui.test.v2.runDesktopComposeUiTest
import java.io.File
import kotlin.math.abs
import kotlin.math.roundToInt
import kotlin.test.*
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.text.TextLayoutResult
import ru.aequicor.uikit.chat.*
import ru.aequicor.uikit.theme.*
import ru.aequicor.uikit.tokens.AuroraMotion

class AutomaticMotionTest {
    private val progress = WorkStep("check", "Проверка", WorkStatus.Running, listOf(
        ToolEvent("build", "Компиляция", WorkStatus.Completed, content = listOf(ToolContent.Text("Сборка прошла"))),
        ToolEvent("tests", "Запуск тестов", WorkStatus.Running, content = listOf(ToolContent.Text("Идёт проверка"))),
    ))
    private val question = UserMessage("ask", ChatDraft("Всё готово?"), "14:01")
    private val turn = ChatTurn(ChatAttempt("motion", 2), "ask", "reply")
    private val reply = AgentMessage("reply", steps = listOf(progress), status = ReplyStatus.Running)
    private val finished = reply.copy(text = "Готово.", time = "14:06", status = ReplyStatus.Completed,
        steps = listOf(progress.copy(status = WorkStatus.Completed, events = progress.events.map {
            it.copy(status = WorkStatus.Completed)
        })))

    private fun DesktopComposeUiTest.tick() {
        mainClock.advanceTimeByFrame()
        waitForIdle()
    }

    private fun log(test: String, text: String) {
        val pass = System.getenv("AURORA_PAIR_CAPTURE") ?: return
        val file = File("build/visual-gate/chat-motion/$pass/$test.csv")
        file.parentFile.mkdirs()
        file.writeText(text)
    }

    @Test fun completionExchangesHeightWithTheFinalAnswerWithoutABounce() {
        for (expanded in listOf(false, true)) runDesktopComposeUiTest(920, 712) {
            val state = AgentChatState(ChatSnapshot("motion", listOf(question, reply), turn = turn))
            setContent { AuroraTheme(ThemeMode.AuroraLight) { AuroraAgentChat(state, {}, Modifier.fillMaxSize()) } }
            if (expanded) onNodeWithTag("tool-build").performClick()
            val row = onNodeWithTag("message-reply")
            val user = onNodeWithTag("message-ask")
            mainClock.advanceTimeBy(760)
            val before = row.fetchSemanticsNode().boundsInRoot
            val userAt = user.fetchSemanticsNode().boundsInRoot
            val heights = mutableListOf(before.height.roundToInt())
            val trace = StringBuilder("frame,width,height,y\n")
            mainClock.autoAdvance = false
            runOnIdle { state.receive(turn.attempt, 1, finished) }
            repeat(36) { frame ->
                tick()
                val r = row.fetchSemanticsNode().boundsInRoot
                assertEquals(userAt, user.fetchSemanticsNode().boundsInRoot)
                assertEquals(before.top, r.top)
                heights += r.height.roundToInt()
                trace.appendLine("$frame,${r.width},${r.height},${r.top}")
                if (frame in listOf(0, 4, 10, 17, 25, 35)) chatCapture("auto-$expanded-$frame")
            }
            log("completion-$expanded", trace.toString())
            assertTrue(heights.last() < heights.first())
            assertTrue(heights.zipWithNext().all { (a,b) -> b <= a + 1 }, "Panel height reversed $heights")
            val range = heights.first() - heights.last()
            assertTrue(heights.zipWithNext().all { (a,b) -> abs(a-b) <= range * .2f + 1 }, "Single-frame snap $heights")
            mainClock.autoAdvance = true
            onNodeWithTag("work-reply").assertDoesNotExist()
            onNodeWithText("Готово.").assertIsDisplayed()
            if (expanded) {
                row.performMouseInput { moveTo(center) }
                mainClock.advanceTimeBy(900)
                onNodeWithTag("toggle-work-reply").performClick()
                onNodeWithTag("step-check").performClick()
                onNodeWithTag("tool-output-build").assertIsDisplayed()
            }
        }
    }

    @Test fun reversingTheBadgeDoesNotReplayItsDelayOrFlash() {
        for (mode in ThemeMode.entries) for (palette in AuroraPalette.entries) runDesktopComposeUiTest(806, 560) {
            val state = AgentChatState(ChatSnapshot("badge", listOf(finished.copy(steps = emptyList()))))
            val paper = if (mode.isDark) Color.Black else Color.White
            setContent {
                AuroraTheme(mode, palette = palette) {
                    AuroraAgentChat(state, {}, Modifier.fillMaxSize(), backdropColor = paper)
                }
            }
            val body = onNodeWithTag("message-reply")
            val button = onNodeWithTag("message-menu-reply")
            val feed = onNodeWithTag("chat-feed")
            mainClock.advanceTimeBy(500)
            val start = body.fetchSemanticsNode().boundsInRoot
            val icon = button.fetchSemanticsNode().boundsInRoot
            val samples = mutableListOf<Float>()
            fun take(n: Int) = repeat(n) {
                tick()
                val rect = button.fetchSemanticsNode().boundsInRoot
                assertEquals(icon, rect)
                assertEquals(start, body.fetchSemanticsNode().boundsInRoot)
                val rgb = captureToImage().toPixelMap()[rect.center.x.toInt(),rect.top.toInt()+9]
                samples += abs(rgb.red - paper.red) + abs(rgb.green - paper.green) + abs(rgb.blue - paper.blue)
            }
            mainClock.autoAdvance = false
            body.performMouseInput { moveTo(center, delayMillis = 0) }
            take(54)
            feed.performMouseInput { moveTo(Offset(16f,370f), delayMillis = 0) }
            take(8)
            body.performMouseInput { moveTo(center, delayMillis = 0) }
            take(19)
            feed.performMouseInput { moveTo(Offset(16f,370f), delayMillis = 0) }
            take(21)
            val peak = samples.max()
            assertTrue(peak > .1f)
            val curve = samples.map { it / peak }
            log("badge-$mode-$palette", "frame,coverage\n" + curve.mapIndexed { i, v -> "$i,$v" }.joinToString("\n"))
            assertTrue(curve.take(29).all { it < .02f }, curve.toString())
            // Return at frame 63, with about a fifth of the badge still visible.
            // A shortened tween reaches 80% by frame 68. Studio's full 220 ms
            // reversal is only two thirds of the way there, without a new dwell.
            assertTrue(curve[63] in .12f.. .30f && curve[68] in .54f.. .71f, curve.toString())
            assertTrue(curve[53] > .98f && curve[61] in .05f.. .90f && curve[80] > .98f && curve.last() < .02f,
                curve.toString())
            assertTrue(curve.zipWithNext().all { (a,b) -> abs(a-b) <= .28f }, "Opacity snap $curve")
            mainClock.autoAdvance = true
        }
    }

    @Test fun aChatWithNoToolbarKeepsItsFirstPromptReadable() = runDesktopComposeUiTest(940, 700) {
        val state = AgentChatState(ChatSnapshot("motion", listOf(question, finished)))
        setContent { AuroraTheme(ThemeMode.AuroraLight) { AuroraAgentChat(state, {}, Modifier.fillMaxSize()) } }
        onNodeWithTag("message-reply").performMouseInput { moveTo(center) }
        mainClock.advanceTimeBy(925)
        onNodeWithTag("toggle-work-reply").performClick()
        mainClock.advanceTimeBy(520)
        chatCapture("pair-bare")
        val t = onNodeWithTag("message-text-ask", useUnmergedTree = true).fetchSemanticsNode()
        assertTrue(t.positionInRoot.y >= 0f && t.boundsInRoot.height >= t.size.height - 1)
    }

    @Test fun newEventsArriveTogetherAndNeverReplayWhenOnlyTheLabelChanges() = runDesktopComposeUiTest(920, 725) {
        val state = AgentChatState(ChatSnapshot("motion", listOf(question, reply), turn = turn))
        setContent { AuroraTheme(ThemeMode.AuroraLight) { AuroraAgentChat(state, {}, Modifier.fillMaxSize()) } }
        val bubble = onNodeWithTag("message-reply")
        mainClock.advanceTimeBy(1000)
        val before = bubble.fetchSemanticsNode().boundsInRoot
        mainClock.autoAdvance = false
        val added = progress.events + listOf(
            ToolEvent("a", "Сверяю файлы", WorkStatus.Running),
            ToolEvent("b", "Открываю отчёт", WorkStatus.Running),
        )
        runOnIdle { state.receive(turn.attempt, 1, reply.copy(steps = listOf(progress.copy(events = added)))) }
        val heights = mutableListOf<Float>()
        repeat(20) { i ->
            tick()
            heights += bubble.fetchSemanticsNode().boundsInRoot.height
            if (i in listOf(0, 3, 6, 10, 17)) chatCapture("event-arrival-$i")
        }
        assertEquals(before.height, heights.first())
        assertTrue(heights.zipWithNext().all { (a, b) -> b - a in 0f..18f }, heights.toString())
        assertTrue(heights.distinct().size >= 5, heights.toString())
        assertEquals(before.height + 64, heights.last())
        onNodeWithTag("tool-b").assertIsDisplayed()
        val changed = added.dropLast(1) + added.last().copy(title = "Отчёт", status = WorkStatus.Completed)
        runOnIdle { state.receive(turn.attempt, 2, reply.copy(steps = listOf(progress.copy(events = changed)))) }
        repeat(13) {
            tick()
            assertEquals(heights.last(), bubble.fetchSemanticsNode().boundsInRoot.height)
        }
        mainClock.autoAdvance = true
    }

    @Test fun aFormattedChunkIsLaidOutOnceWhileItsNewWordsFadeIn() = runDesktopComposeUiTest(715, 540) {
        val initial = AgentMessage("reply", "План", status = ReplyStatus.Running)
        val state = AgentChatState(ChatSnapshot("motion", listOf(question, initial), turn = turn))
        setContent {
            AuroraTheme(ThemeMode.AuroraLight) {
                AuroraAgentChat(state, {}, Modifier.fillMaxSize(), backdropColor = Color.White)
            }
        }
        mainClock.advanceTimeBy(800)
        mainClock.autoAdvance = false
        val chunk = "План **проверен**. Изменения уже видны на всех платформах, в том числе при узком окне."
        runOnIdle { state.receive(turn.attempt, 1, initial.copy(text = chunk)) }
        tick()
        val label = onNodeWithText("План проверен.", substring = true, useUnmergedTree = true)
        val layouts = mutableListOf<TextLayoutResult>()
        label.performSemanticsAction(SemanticsActions.GetTextLayoutResult) { assertTrue(it(layouts)) }
        val layout = layouts.single()
        val bounds = label.fetchSemanticsNode().boundsInRoot
        assertTrue(layout.lineCount >= 2)
        assertTrue(layout.layoutInput.text.spanStyles.isNotEmpty())
        val values = mutableListOf<Float>()
        val stable = mutableListOf<Float>()
        repeat(19) { frame ->
            val pixels = captureToImage().toPixelMap()
            fun darkest(offset: Int): Float {
                val letter = layout.getBoundingBox(offset)
                var value = 1f
                for (dx in letter.left.roundToInt() until letter.right.roundToInt())
                    for (dy in letter.top.roundToInt() until letter.bottom.roundToInt())
                        value = minOf(value, pixels[bounds.left.toInt()+dx, bounds.top.toInt()+dy].red)
                return value
            }
            stable += darkest(0)
            values += darkest(5)
            assertEquals(bounds, label.fetchSemanticsNode().boundsInRoot)
            if (frame in listOf(0, 4, 8, 17)) chatCapture("words-$frame")
            tick()
        }
        assertTrue(stable.distinct().size == 1 && stable.first()<.5f, stable.toString())
        assertTrue(values.first()>.9f && values.last()<.5f && values.distinct().size >= 5, values.toString())
        assertTrue(values.zipWithNext().all { (a,b) -> b<=a+.02f }, values.toString())
        log("word-ink", "frame,old,new\n" + values.indices.joinToString("\n") { "$it,${stable[it]},${values[it]}" })
        mainClock.autoAdvance = true
    }

    @Test fun reasoningWithEmbeddedBlocksDoesNotJumpAtEitherEnd() {
        val status = WorkStatus.Completed
        val markdown = "Проверил **формат** вывода.\n\n```kotlin\nval x = 2\nval y = 4\nprintln(x + y)\n```\n\nИтог."
        val thought = ToolEvent("thought", "Сравнение", status, ToolKind.Think,
            content = listOf(ToolContent.Markdown(markdown)))
        val stage = WorkStep("step", "Отчёт", status, listOf(thought, ToolEvent("after", "Продолжение", status)))
        val response = finished.copy(steps = listOf(stage))
        for (width in listOf(320, 880)) runDesktopComposeUiTest(width, 886) {
            val state = AgentChatState(ChatSnapshot("blocks", listOf(question, response)))
            setContent { AuroraTheme(ThemeMode.AuroraLight) { AuroraAgentChat(state, {}, Modifier.fillMaxSize()) } }
            onNodeWithTag("message-reply").performMouseInput { moveTo(center) }
            mainClock.advanceTimeBy(990)
            onNodeWithTag("toggle-work-reply").performClick()
            onNodeWithTag("step-step").performClick()
            waitForIdle()
            val title = onNodeWithTag("tool-thought")
            val after = onNodeWithTag("tool-after")
            val anchor = title.fetchSemanticsNode().boundsInRoot.top
            val trace = StringBuilder("open,frame,y\n")
            mainClock.autoAdvance = false
            val opened = mutableListOf<Int>()
            val closed = mutableListOf<Int>()
            for (expanding in listOf(true, false)) {
                val points = if (expanding) opened else closed
                points += after.fetchSemanticsNode().boundsInRoot.top.roundToInt()
                title.performClick()
                repeat(21) { frame ->
                    tick()
                    val y = after.fetchSemanticsNode().boundsInRoot.top.roundToInt()
                    trace.appendLine("$expanding,$frame,$y")
                    points += y
                    assertEquals(anchor, title.fetchSemanticsNode().boundsInRoot.top)
                    if (frame == 20 || expanding && frame == 12) chatCapture("code-reason-$width-$expanding-$frame")
                }
            }
            log("reasoning-code-$width", trace.toString())
            mainClock.autoAdvance = true
            val distance = opened.last() - opened.first()
            assertTrue(distance > 65, opened.toString())
            assertEquals(opened.first(), closed.last())
            // The last step of a fast-out, slow-in reveal must be smaller than the one before it.
            // A fallback text-only estimate used to add another 14 px for fenced code here.
            val end = opened.indexOf(opened.last())
            assertTrue(opened.last() - opened[end - 1] <= 2, "End $width $opened")
            assertTrue(closed.first() - closed.first { it != closed.first() } <= 1 + distance * .03f, "Start $width $closed")
            val bounds = after.fetchSemanticsNode().boundsInRoot
            assertTrue(bounds.height <= 26f, "Short name wrapped at $width: $bounds")
            after.performMouseInput { moveTo(center) }
            mainClock.advanceTimeBy(400)
            assertEquals(bounds, after.fetchSemanticsNode().boundsInRoot)
            chatCapture("code-reason-$width-hover")
            for (series in listOf(opened, closed.asReversed())) {
                assertTrue(series.zipWithNext().all { (a, b) -> b - a >= -1 && b - a <= distance * .26f + 1 }, "$width $series")
            }
        }
    }

    @Test fun revokingTheLastActionClosesTheMenuOnceWithoutReopeningIt() = runDesktopComposeUiTest(816, 512) {
        val answer = finished.copy(steps = emptyList())
        val state = AgentChatState(ChatSnapshot("changing", listOf(answer)))
        setContent { AuroraTheme(ThemeMode.AuroraLight) { AuroraAgentChat(state, {}, Modifier.fillMaxSize()) } }
        val button = onNodeWithTag("message-menu-reply")
        val panel = onNodeWithTag("chat-action-menu", useUnmergedTree = true)
        button.performSemanticsAction(SemanticsActions.OnClick)
        waitForIdle()
        val before = panel.fetchSemanticsNode().boundsInWindow
        mainClock.autoAdvance = false
        runOnIdle { state.updatePresentation(messages = listOf(answer.copy(text = ""))) }
        repeat(4) { tick() }
        // Keep the old labels as paint only. Do not jump to the new trigger.
        assertEquals(before, panel.fetchSemanticsNode().boundsInWindow)
        button.assertDoesNotExist()
        repeat(14) { tick() }
        panel.assertDoesNotExist()
        mainClock.autoAdvance = true
        runOnIdle { state.updatePresentation(messages = listOf(answer)) }
        waitForIdle()
        button.assertExists()
        panel.assertDoesNotExist()
        button.performSemanticsAction(SemanticsActions.OnClick)
        waitForIdle()
        panel.assertIsDisplayed()
    }
}
