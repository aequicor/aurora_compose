@file:OptIn(androidx.compose.ui.test.ExperimentalTestApi::class)

package ru.aequicor.chat

import androidx.compose.foundation.layout.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.graphics.toPixelMap
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.*
import androidx.compose.ui.test.v2.runDesktopComposeUiTest
import androidx.compose.ui.unit.dp
import kotlin.math.abs
import kotlin.math.roundToInt
import kotlin.test.*
import kotlin.time.Duration
import ru.aequicor.uikit.chat.*
import ru.aequicor.uikit.components.ai_chat.items.AuroraWorkStep
import ru.aequicor.uikit.theme.*
import ru.aequicor.uikit.tokens.AuroraMotion
import ru.aequicor.uikit.tokens.AuroraSpacing
import ru.aequicor.uikit.tokens.AuroraStrings as S

class WorkStepTest {
    private val event = ToolEvent("read", "README.md", WorkStatus.Completed, ToolKind.Read, content = listOf(ToolContent.Text("Ready")))
    private val step = WorkStep("check", "Inputs", WorkStatus.Completed, listOf(event))

    @Test fun singleEventKeepsTheHeadingAndItsOutputThroughUpdates() = runDesktopComposeUiTest(320, 440) {
        var item by mutableStateOf(step)
        val requests = mutableListOf<Boolean>()
        setContent {
            AuroraTheme(ThemeMode.AuroraDark, motion = AuroraMotion(normal = Duration.ZERO, fast = Duration.ZERO)) {
                AuroraWorkStep(item, onExpandedChange = { requests += it })
            }
        }
        val header = onNodeWithTag("step-check")
        header.assertHasClickAction().requestFocus().performKeyInput { pressKey(Key.Spacebar) }
        onNodeWithTag("tool-read").performTouchInput { click() }
        onNodeWithText("Ready").assertIsDisplayed()
        header.performClick()
        onNodeWithTag("tool-read").assertDoesNotExist()
        runOnIdle { item = step.copy(events = listOf(event.copy(content = listOf(ToolContent.Text("Updated")))), summary = "Done") }
        onNodeWithText("Done").assertIsDisplayed()
        header.performClick()
        onNodeWithText("Updated").assertIsDisplayed()
        assertEquals(listOf(true, false, true), requests)
        runOnIdle { item = step.copy(id = "new") }
        onNodeWithTag("tool-read").assertDoesNotExist()
        onNodeWithTag("step-new").performClick()
        onNodeWithTag("tool-output-read").assertDoesNotExist()
        runOnIdle { item = step.copy(events = emptyList(), summary = "No calls") }
        header.assert(SemanticsMatcher.keyNotDefined(SemanticsActions.OnClick))
        onNodeWithText("No calls").assertIsDisplayed()
    }

    @Test fun controlledReversalAndAutomaticCompletionHaveSeparateOwners() = runDesktopComposeUiTest(480, 520) {
        var external by mutableStateOf<Boolean?>(false)
        var item by mutableStateOf(step.copy(status = WorkStatus.Running))
        val requests = mutableListOf<Boolean>()
        setContent {
            AuroraTheme(ThemeMode.AuroraLight) {
                Column {
                    Spacer(Modifier.height(88.dp))
                    AuroraWorkStep(item, expanded = external, onExpandedChange = { requests += it })
                }
            }
        }
        val header = onNodeWithTag("step-check")
        header.performClick()
        assertEquals(listOf(true), requests)
        onNodeWithTag("tool-read").assertDoesNotExist()
        val origin = header.fetchSemanticsNode().boundsInRoot
        val panel = onNodeWithTag("work-step-view")
        val closed = panel.fetchSemanticsNode().size.height
        mainClock.autoAdvance = false
        fun heights(count: Int) = List(count) {
            mainClock.advanceTimeByFrame()
            waitForIdle()
            assertEquals(origin, header.fetchSemanticsNode().boundsInRoot)
            panel.fetchSemanticsNode().size.height
        }
        runOnIdle { external = true }
        val opening = heights(7)
        runOnIdle { external = false }
        val reversing = heights(20)
        assertEquals(closed, reversing.last())
        runOnIdle { external = null }
        val running = heights(20)
        assertTrue(opening.last() in (closed + 1) until running.last())
        assertTrue(reversing.distinct().size >= 4)
        assertTrue((opening + reversing + running).zipWithNext().all { (a, b) ->
            abs(a-b) < (running.last()-closed)*.45
        })
        runOnIdle { item = step.copy(summary = "Done") }
        heights(28)
        onNodeWithText("Done").assertIsDisplayed()
        onNodeWithTag("tool-read").assertDoesNotExist()
        assertEquals(listOf(true), requests)
        mainClock.autoAdvance = true
    }

    @Test fun wrappedHeadingAlignsMarkerAndCountWithTheFirstLine() {
        for (mode in ThemeMode.entries) runDesktopComposeUiTest(320, 320) {
            val title = "First line\nSecond line"
            var marker = Color.Transparent
            setContent {
                AuroraTheme(mode, spacing = AuroraSpacing(medium = 16.dp, small = 10.dp)) {
                    marker = Aurora.colors.chatStep
                    AuroraWorkStep(step.copy(title = title))
                }
            }
            val row = onNodeWithTag("step-check").fetchSemanticsNode().boundsInRoot
            val label = onNodeWithText(title, useUnmergedTree = true).fetchSemanticsNode().boundsInRoot
            val count = onNodeWithText("1 " + S.ChatCallOne.ru, useUnmergedTree = true).fetchSemanticsNode().boundsInRoot
            val first = label.top + label.height / 4f
            assertEquals(16f, row.left)
            assertEquals(10f, row.top)
            assertTrue(abs(first - count.center.y) <= 1f, "$label / $count")
            val pixels = captureToImage().toPixelMap()
            val x = row.left.roundToInt() + 5
            assertEquals(marker.toArgb(), pixels[x, first.roundToInt()].toArgb())
            assertNotEquals(marker.toArgb(), pixels[x, label.center.y.roundToInt()].toArgb())
        }
    }

    @Test fun emptyStepAnnouncesOnlyItsStatusAndOmitsBlankSummary() = runDesktopComposeUiTest(320, 320) {
        var result by mutableStateOf<String?>(null)
        setContent {
            AuroraTheme(ThemeMode.AuroraLight) {
                AuroraWorkStep(step.copy(events = emptyList(), summary = result), expanded = true)
            }
        }
        val heading = onNodeWithTag("step-check")
        heading.assert(SemanticsMatcher.keyNotDefined(SemanticsActions.OnClick))
        heading.assert(SemanticsMatcher.expectValue(SemanticsProperties.StateDescription, S.ChatDone.ru))
        val panel = onNodeWithTag("work-step-view")
        val height = panel.fetchSemanticsNode().size.height
        runOnIdle { result = "  \n " }
        assertEquals(height, panel.fetchSemanticsNode().size.height)
        runOnIdle { result = "No pending calls" }
        onNodeWithText("No pending calls").assertIsDisplayed()
        assertTrue(panel.fetchSemanticsNode().size.height > height)
    }

    @Test fun nestedStreamEndsWithoutTogglingParentOrSibling() = runDesktopComposeUiTest(320, 520) {
        val thinking = ToolEvent("plan", "Plan", WorkStatus.Running, ToolKind.Think)
        var current by mutableStateOf(thinking)
        val changes = mutableListOf<Boolean>()
        setContent {
            AuroraTheme(ThemeMode.AuroraDark, motion = AuroraMotion(normal = Duration.ZERO, fast = Duration.ZERO)) {
                AuroraWorkStep(step.copy(status = WorkStatus.Running, events = listOf(current, event)),
                    onExpandedChange = { changes += it })
            }
        }
        val status = onNodeWithTag("stream-status", useUnmergedTree = true)
        val start = status.fetchSemanticsNode().boundsInRoot
        onNodeWithTag("tool-read").performClick()
        runOnIdle { current = thinking.copy(content = listOf(ToolContent.Text("Check inputs"))) }
        assertEquals(start, status.fetchSemanticsNode().boundsInRoot)
        runOnIdle { current = current.copy(status = WorkStatus.Completed) }
        status.assertDoesNotExist()
        onNodeWithTag("tool-preview-plan").performClick()
        onNodeWithTag("tool-output-plan").assertIsDisplayed()
        onNodeWithTag("tool-output-read").assertIsDisplayed()
        assertTrue(changes.isEmpty())
    }
}
