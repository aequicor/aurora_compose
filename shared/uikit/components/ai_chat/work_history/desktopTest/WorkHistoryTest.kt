@file:OptIn(androidx.compose.ui.test.ExperimentalTestApi::class)

package ru.aequicor.chat

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.graphics.toPixelMap
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.*
import androidx.compose.ui.test.v2.runDesktopComposeUiTest
import androidx.compose.ui.unit.dp
import kotlin.math.abs
import kotlin.math.roundToInt
import kotlin.test.*
import kotlin.time.Duration
import ru.aequicor.uikit.chat.*
import ru.aequicor.uikit.components.ai_chat.*
import ru.aequicor.uikit.theme.*
import ru.aequicor.uikit.tokens.AuroraMotion
import ru.aequicor.uikit.tokens.AuroraSpacing
import ru.aequicor.uikit.tokens.AuroraStrings as S

class WorkHistoryTest {
    private val call = ToolEvent("check", "Inspect", WorkStatus.Completed, content = listOf(ToolContent.Text("Passed")))
    private val stage = WorkStep("tests", "Tests", WorkStatus.Completed,
        listOf(call, ToolEvent("other", "Review", WorkStatus.Completed)), "Summary")

    @Test fun orderedItemsShareOneStageAndTheAnswerStaysOutsideIt() {
        for (mode in ThemeMode.entries) runDesktopComposeUiTest(320, 680) {
            val first = WorkEntry.Item(ToolEvent("plan", "Thinking", WorkStatus.Completed, ToolKind.Think,
                content = listOf(ToolContent.Text("Details"))))
            val entries = listOf(first, WorkEntry.Item(call, "Review"), WorkEntry.Text("summary", "Summary"),
                WorkEntry.Item(call.copy(id = "last", title = "Build")), WorkEntry.Text("answer", "Answer"))
            var message by mutableStateOf(workMessage("demo", entries))
            setContent {
                AuroraTheme(mode, spacing = AuroraSpacing(medium = 16.dp, small = 10.dp),
                    motion = AuroraMotion(normal = Duration.ZERO, fast = Duration.ZERO)) {
                    Box(Modifier.fillMaxSize().background(Aurora.colors.background)) {
                        AuroraWorkHistoryWithAnswer(message)
                    }
                }
            }
            val header = onNodeWithTag("toggle-work-demo")
            val answer = onNodeWithText("Answer")
            answer.assertIsDisplayed()
            onNodeWithText("Summary").assertDoesNotExist()
            header.performMouseInput { moveTo(center); press() }
            answer.assertIsDisplayed()
            header.performMouseInput { release(); exit() }
            onNodeWithText("Summary").assertIsDisplayed()
            onNodeWithTag("step-last").assertDoesNotExist()
            onNodeWithTag("tool-last").assertIsDisplayed()
            val group = onNodeWithTag("step-plan")
            group.requestFocus().performKeyInput { pressKey(Key.Enter) }
            val thinking = onNodeWithTag("tool-plan").assertIsDisplayed()
            val inspect = onNodeWithTag("tool-check").assertIsDisplayed()
            assertTrue(thinking.fetchSemanticsNode().boundsInRoot.bottom <= inspect.fetchSemanticsNode().boundsInRoot.top)
            assertTrue(onNodeWithTag("work-history-view").fetchSemanticsNode().boundsInRoot.bottom <=
                answer.fetchSemanticsNode().boundsInRoot.top)
            chatCapture("ordered-work-$mode")
            group.performKeyInput { pressKey(Key.Tab) }
            thinking.assertIsFocused()
            thinking.performKeyInput {
                keyDown(Key.ShiftLeft)
                pressKey(Key.Tab)
                keyUp(Key.ShiftLeft)
            }
            group.assertIsFocused()
            header.performTouchInput { click() }
            group.assertDoesNotExist()
            answer.assertIsDisplayed()
            runOnIdle { message = workMessage("direct", listOf(entries.last())) }
            onNodeWithTag("work-history-view").assertDoesNotExist()
            answer.assertIsDisplayed()
        }
    }

    @Test fun firstRequestHandsOffToTheOnlyCallAndKeepsItsOutput() {
        for (mode in ThemeMode.entries) for (reduced in listOf(false, true)) runDesktopComposeUiTest(320, 520) {
            val first = WorkEntry.Item(call)
            var entries by mutableStateOf<List<WorkEntry>>(listOf(first))
            var marker = Color.Unspecified
            mainClock.autoAdvance = false
            setContent {
                val motion = if (reduced) AuroraMotion(normal = Duration.ZERO) else AuroraMotion()
                AuroraTheme(mode, motion = motion) {
                    marker = Aurora.colors.chatStep
                    AuroraWorkHistoryWithAnswer(workMessage("reply", entries, ReplyStatus.Running))
                }
            }
            fun tick(ms: Long) { mainClock.advanceTimeBy(ms); waitForIdle() }
            tick(500)
            val dots = onNodeWithTag("request-dots", useUnmergedTree = true)
            val bounds = dots.assertIsDisplayed().fetchSemanticsNode().boundsInRoot
            fun pixels(): List<Int> {
                val image = captureToImage().toPixelMap()
                return (0..2).map { i -> image[bounds.left.roundToInt() + 2 + i * 6, bounds.top.roundToInt() + 12].toArgb() }
            }
            val frames = List(6) { tick(120); pixels() }
            assertEquals(reduced, frames.distinct().size == 1)
            assertEquals(bounds, dots.fetchSemanticsNode().boundsInRoot)
            val tool = onNodeWithTag("tool-check")
            tool.performClick()
            tick(500)
            onNodeWithText("Passed").assertIsDisplayed()
            val next = WorkEntry.Item(call.copy(id = "next", title = "Next", content = emptyList()))
            runOnIdle { entries = listOf(first, WorkEntry.Text("result", "Summary"), next) }
            val tops = List(27) { tick(16); tool.fetchSemanticsNode().boundsInRoot.top }
            if (!reduced) assertTrue(tops.distinct().size > 3, tops.toString())
            dots.assertIsDisplayed()
            onNodeWithText("Passed").assertIsDisplayed()
            val summary = onNodeWithText("Summary").assertIsDisplayed().fetchSemanticsNode().boundsInRoot
            val following = onNodeWithTag("step-next").assertIsDisplayed().fetchSemanticsNode().boundsInRoot
            assertEquals(12f, following.top - summary.bottom, "The stage entrance must retain its leading gap")
            onNodeWithTag("tool-next").assertIsDisplayed()
            onNodeWithTag("step-check").assertDoesNotExist()
            runOnIdle { entries = entries + WorkEntry.Text("next-summary", "Finished") }
            tick(500)
            dots.assertDoesNotExist()
            val image = captureToImage().toPixelMap()
            for (id in listOf("check", "next")) {
                onNodeWithTag("step-$id").assertDoesNotExist()
                val row = onNodeWithTag("tool-$id").assertIsDisplayed().fetchSemanticsNode().boundsInRoot
                assertEquals(marker.toArgb(), image[row.left.roundToInt() + 5, row.center.y.roundToInt()].toArgb())
            }
        }
    }

    @Test fun onlyAnIntermediateTextSplitsTheSameCallsInHistory() = runDesktopComposeUiTest(320, 540) {
        val second = stage.events.last()
        var summary by mutableStateOf<String?>(null)
        setContent {
            AuroraTheme(ThemeMode.AuroraLight) {
                AuroraWorkHistory(listOf(
                    stage.copy(id = call.id, events = listOf(call), summary = summary),
                    stage.copy(id = second.id, events = listOf(second)),
                ), expanded = true)
            }
        }
        onNodeWithTag("step-check").performClick()
        onNodeWithTag("tool-check").assertIsDisplayed()
        onNodeWithTag("tool-other").assertIsDisplayed()
        onNodeWithTag("step-other").assertDoesNotExist()
        runOnIdle { summary = "First result" }
        onNodeWithTag("step-check").assertDoesNotExist()
        onNodeWithText("First result").assertIsDisplayed()
        onNodeWithTag("tool-other").assertIsDisplayed()
        runOnIdle { summary = " " }
        onNodeWithTag("step-check").assertIsDisplayed()
        onNodeWithTag("tool-other").assertIsDisplayed()
    }

    @Test fun parentOwnsDisclosureAndReversalKeepsTheHeaderStill() {
        for ((width, top) in listOf(320 to 8, 560 to 180, 420 to 340)) runDesktopComposeUiTest(width, 620) {
            var open by mutableStateOf(false)
            val requests = mutableListOf<Boolean>()
            setContent {
                AuroraTheme(ThemeMode.AuroraLight) {
                    Column {
                        Spacer(Modifier.height(top.dp))
                        AuroraWorkHistory(listOf(stage, WorkStep("next", "Release", WorkStatus.Completed)),
                            title = "Plan", expanded = open, onExpandedChange = { requests += it })
                        Spacer(Modifier.testTag("after-plan").height(8.dp).fillMaxWidth())
                    }
                }
            }
            val header = onNodeWithTag("toggle-work-history")
            val origin = header.fetchSemanticsNode().boundsInRoot
            header.requestFocus().performKeyInput { pressKey(Key.Spacebar) }
            onNodeWithTag("step-tests").assertDoesNotExist()
            assertEquals(listOf(true), requests)
            mainClock.autoAdvance = false
            fun bottom(): Int {
                val bounds = onNodeWithTag("work-history-view").fetchSemanticsNode().boundsInRoot
                assertEquals(origin, header.fetchSemanticsNode().boundsInRoot)
                assertEquals(bounds.bottom, onNodeWithTag("after-plan").fetchSemanticsNode().boundsInRoot.top)
                return bounds.bottom.toInt()
            }
            fun frames(n: Int) = List(n) {
                mainClock.advanceTimeByFrame()
                waitForIdle()
                bottom()
            }
            val closed = bottom()
            runOnIdle { open = true }
            val opening = frames(7)
            header.performMouseInput { click(center) }
            assertEquals(listOf(true, false), requests)
            runOnIdle { open = false }
            val reversed = frames(20)
            assertEquals(closed, reversed.last())
            runOnIdle { open = true }
            val full = frames(20)
            val travel = full.last() - closed
            assertTrue(travel > 0 && opening.last() in (closed + 1) until full.last(), "$opening / $full")
            assertTrue(reversed.distinct().size > 3)
            assertTrue(full.zipWithNext().all { (a, b) -> b >= a })
            assertTrue((opening + reversed + full).zipWithNext().all { (a, b) -> abs(b - a) < travel * .45 })
            mainClock.autoAdvance = true
        }
    }

    @Test fun summaryAndNestedOutputSurviveFolding() = runDesktopComposeUiTest(320, 520) {
        var steps by mutableStateOf(listOf(stage))
        setContent {
            AuroraTheme(ThemeMode.AuroraDark, motion = AuroraMotion(normal = Duration.ZERO, fast = Duration.ZERO)) {
                AuroraWorkHistory(steps, expanded = true)
            }
        }
        val row = onNodeWithTag("step-tests")
        onNodeWithText("Summary").assertIsDisplayed()
        row.performTouchInput { click() }
        onNodeWithTag("tool-check").performClick()
        onNodeWithText("Passed").assertIsDisplayed()
        row.performClick()
        onNodeWithText("Summary").assertIsDisplayed()
        onNodeWithTag("tool-check").assertDoesNotExist()
        runOnIdle { steps = listOf(stage.copy(events = listOf(call.copy(content = listOf(ToolContent.Text("Updated"))), stage.events.last()))) }
        row.performClick()
        onNodeWithText("Updated").assertIsDisplayed()
        runOnIdle { steps = listOf(stage.copy(events = listOf(call))) }
        row.assertDoesNotExist()
        onNodeWithText("Summary").assertIsDisplayed()
        onNodeWithText("Passed").assertIsDisplayed()
        runOnIdle { steps = listOf(stage.copy(events = listOf(call), summary = null)) }
        row.assertDoesNotExist()
        onNodeWithTag("tool-check").assertIsDisplayed()
        runOnIdle { steps = emptyList() }
        onNodeWithText(S.ChatNoHistory.ru).assertIsDisplayed()
    }

    @Test fun runningChangesResetTheAutomaticChoiceWithoutSendingAUserRequest() = runDesktopComposeUiTest(420, 400) {
        var status by mutableStateOf(WorkStatus.Waiting)
        val requests = mutableListOf<Boolean>()
        setContent {
            AuroraTheme(ThemeMode.AuroraLight) {
                AuroraWorkHistory(listOf(stage.copy(status = status)), title = " ",
                    onExpandedChange = { requests += it })
            }
        }
        val step = onNodeWithTag("step-tests")
        step.assertDoesNotExist()
        runOnIdle { status = WorkStatus.Running }
        mainClock.advanceTimeBy(480)
        step.assertIsDisplayed()
        onNodeWithTag("tool-check").assertIsDisplayed()
        onNodeWithTag("toggle-work-history").performClick()
        mainClock.advanceTimeBy(480)
        step.assertDoesNotExist()
        runOnIdle { status = WorkStatus.Completed }
        mainClock.advanceTimeBy(480)
        step.assertDoesNotExist()
        runOnIdle { status = WorkStatus.Running }
        mainClock.advanceTimeBy(480)
        step.assertIsDisplayed()
        runOnIdle { status = WorkStatus.Completed }
        mainClock.advanceTimeBy(480)
        step.assertDoesNotExist()
        assertEquals(listOf(false), requests)
    }
}
