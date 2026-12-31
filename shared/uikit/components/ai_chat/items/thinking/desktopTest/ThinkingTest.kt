@file:OptIn(androidx.compose.ui.test.ExperimentalTestApi::class)

package ru.aequicor.chat

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.test.*
import androidx.compose.ui.test.v2.runDesktopComposeUiTest
import androidx.compose.ui.unit.dp
import kotlin.test.*
import kotlin.time.Duration
import ru.aequicor.uikit.chat.ToolContent
import ru.aequicor.uikit.chat.ToolEvent
import ru.aequicor.uikit.chat.ToolKind
import ru.aequicor.uikit.chat.WorkStatus
import ru.aequicor.uikit.components.ai_chat.items.AuroraThinking
import ru.aequicor.uikit.components.ai_chat.auroraToolResult
import ru.aequicor.uikit.theme.*
import ru.aequicor.uikit.tokens.AuroraMotion
import ru.aequicor.uikit.tokens.GalleryLanguage
import ru.aequicor.uikit.tokens.LocalGalleryLanguage

class ThinkingTest {
    private val body = "One **note**\nTwo\nThree\nFour\nFive"

    @Test fun lazyThinkingHasOneLocalizedTitleAndNoSecondHeader() {
        for (mode in ThemeMode.entries) runDesktopComposeUiTest(420, 180) {
            val text = "Читаю настройки\nПроверяю зависимости\nСравниваю версии"
            var event by mutableStateOf(ToolEvent("plan", "Thinking", WorkStatus.Running, ToolKind.Think,
                listOf(ToolContent.Text(text))))
            var open by mutableStateOf(false)
            setContent {
                CompositionLocalProvider(LocalGalleryLanguage provides GalleryLanguage.Russian) {
                    AuroraTheme(mode, motion = AuroraMotion(normal = Duration.ZERO, fast = Duration.ZERO)) {
                        LazyColumn(Modifier.fillMaxSize().background(Aurora.colors.background)) {
                            auroraToolResult(event, open, { open = it })
                        }
                    }
                }
            }
            fun checkLabel() {
                onAllNodesWithText("Размышления", substring = true, useUnmergedTree = true).assertCountEquals(1)
                onNodeWithText("Thinking", substring = true, useUnmergedTree = true).assertDoesNotExist()
                onNodeWithTag("copy-output-plan").assertDoesNotExist()
                onAllNodesWithTag("stream-response", useUnmergedTree = true).assertCountEquals(1)
            }
            checkLabel()
            onNodeWithTag("tool-preview-plan").performClick()
            checkLabel()
            onNodeWithTag("tool-output-plan").assertIsDisplayed()
            onNodeWithText(text, useUnmergedTree = true).assertIsDisplayed()
            runOnIdle {
                event = event.copy(status = WorkStatus.Completed,
                    content = listOf(ToolContent.Markdown("$text\n\n**Итог проверки**")))
            }
            checkLabel()
            onNodeWithText("Итог проверки", substring = true, useUnmergedTree = true).assertIsDisplayed()
            chatCapture("thinking-$mode-open")
            onNodeWithTag("tool-plan").performClick()
            checkLabel()
            onNodeWithTag("tool-preview-plan").assertIsDisplayed()
            onNodeWithTag("tool-output-plan").assertDoesNotExist()
            chatCapture("thinking-$mode-closed")
        }
    }

    @Test fun lazyPreviewTracksTheStreamAndKeepsTheSameHeight() = runDesktopComposeUiTest(320, 400) {
        val blocks = listOf(ToolContent.Text("First\n\nSecond\n" + "Middle\n".repeat(100_000) + "Last"))
        var event by mutableStateOf(ToolEvent("phase", "Plan", WorkStatus.Running, ToolKind.Think, blocks))
        var clicks = 0
        setContent {
            AuroraTheme(ThemeMode.AuroraLight, motion = AuroraMotion(normal = Duration.ZERO, fast = Duration.ZERO)) {
                LazyColumn {
                    auroraToolResult(event, expanded = false, onExpandedChange = { if (it) clicks++ })
                }
            }
        }
        val preview = onNodeWithTag("tool-preview-phase")
        val bounds = preview.fetchSemanticsNode().boundsInRoot
        onNodeWithText("Middle\nLast", useUnmergedTree = true).assertIsDisplayed()
        preview.performClick()
        runOnIdle {
            assertEquals(1, clicks)
            event = event.copy(status = WorkStatus.Completed)
        }
        onNodeWithText("First\nSecond", useUnmergedTree = true).assertIsDisplayed()
        assertEquals(bounds, preview.fetchSemanticsNode().boundsInRoot)
    }

    @Test fun previewAndTitleToggleOneDocument() = runDesktopComposeUiTest(320, 480) {
        val changes = mutableListOf<Boolean>()
        setContent {
            AuroraTheme(ThemeMode.AuroraLight) { AuroraThinking(body, onExpandedChange = { changes += it }) }
        }
        val title = onNodeWithTag("tool-thinking")
        val preview = onNodeWithTag("tool-preview-thinking")
        val initial = preview.fetchSemanticsNode().size.height
        preview.performClick()
        mainClock.advanceTimeBy(420)
        assertTrue(onNodeWithTag("tool-output-thinking").fetchSemanticsNode().size.height > initial)
        onAllNodesWithText("One note", substring = true, useUnmergedTree = true).assertCountEquals(1)
        title.requestFocus().performKeyInput { pressKey(Key.Enter) }
        mainClock.advanceTimeBy(420)
        assertEquals(initial, preview.fetchSemanticsNode().size.height)
        assertEquals(listOf(true, false), changes)
    }

    @Test fun controlledExpansionRetainsPlainSource() = runDesktopComposeUiTest(340, 400) {
        val requests = mutableListOf<Boolean>()
        var open by mutableStateOf(false)
        setContent {
            AuroraTheme(ThemeMode.AuroraDark, motion = AuroraMotion(normal = Duration.ZERO, fast = Duration.ZERO)) {
                AuroraThinking(body, markdown = false, expanded = open, onExpandedChange = { requests += it })
            }
        }
        onNodeWithTag("tool-thinking").performClick()
        onNodeWithTag("tool-preview-thinking").assertExists()
        assertEquals(listOf(true), requests)
        runOnIdle { open = true }
        onNodeWithTag("tool-output-thinking").assertIsDisplayed()
        onAllNodesWithText("One **note**", substring = true, useUnmergedTree = true).assertCountEquals(1)
    }

    @Test fun finishingStreamKeepsHeadingAndOneCopyOfText() = runDesktopComposeUiTest(380, 430) {
        var streaming by mutableStateOf(true)
        setContent {
            AuroraTheme(ThemeMode.AuroraLight, motion = AuroraMotion(normal = Duration.ZERO)) {
                AuroraThinking(if (streaming) "Plan" else "Plan ready", title = "Review", streaming = streaming)
            }
        }
        onNodeWithText("Review", useUnmergedTree = true).assertIsDisplayed()
        onNodeWithTag("stream-status", useUnmergedTree = true).assertExists()
        onNodeWithTag("tool-preview-thinking").assertIsDisplayed()
        runOnIdle { streaming = false }
        onNodeWithTag("stream-status", useUnmergedTree = true).assertDoesNotExist()
        onNodeWithTag("tool-preview-thinking").assertIsDisplayed()
        onAllNodesWithText("Review", useUnmergedTree = true).assertCountEquals(1)
        onAllNodesWithText("Plan ready", useUnmergedTree = true).assertCountEquals(1)
    }

    @Test fun streamAndPreviewKeepTheSameWrappedTitleAndTextOrigin() {
        for (markdown in listOf(false, true)) runDesktopComposeUiTest(320, 480) {
            val title = "Review the results of the automated checks for this project"
            val first = "Inspect the project"
            var streaming by mutableStateOf(true)
            setContent {
                AuroraTheme(ThemeMode.AuroraDark, motion = AuroraMotion(normal = Duration.ZERO, fast = Duration.ZERO)) {
                    AuroraThinking(if (streaming) first else "$first and save", title = title,
                        streaming = streaming, markdown = markdown)
                }
            }
            val heading = onNodeWithText(title, useUnmergedTree = true)
            val text = onNodeWithText(first, substring = true, useUnmergedTree = true)
            val bounds = heading.fetchSemanticsNode().boundsInRoot
            val start = text.fetchSemanticsNode().boundsInRoot.topLeft
            onNodeWithTag("tool-thinking").assertHasClickAction()
            runOnIdle { streaming = false }
            onNodeWithTag("tool-thinking").assertHasClickAction()
            assertEquals(bounds, heading.fetchSemanticsNode().boundsInRoot)
            assertEquals(start, text.fetchSemanticsNode().boundsInRoot.topLeft)
        }
    }

    @Test fun draggingPreviewDoesNotOpenItAndAKeyboardReversalKeepsItsAnchor() =
        runDesktopComposeUiTest(320, 480) {
            val requests = mutableListOf<Boolean>()
            setContent {
                AuroraTheme(ThemeMode.AuroraLight) {
                    Column {
                        AuroraThinking("Read documentation\nCheck changes\nBuild\nTest\nPublish",
                            markdown = false, onExpandedChange = { requests += it })
                        Spacer(Modifier.size(4.dp).testTag("next-event"))
                    }
                }
            }
            val preview = onNodeWithTag("tool-preview-thinking")
            val title = onNodeWithTag("tool-thinking")
            val origin = title.fetchSemanticsNode().boundsInRoot
            fun nextTop() = onNodeWithTag("next-event").fetchSemanticsNode().boundsInRoot.top
            val initial = nextTop()
            preview.performMouseInput {
                moveTo(Offset(44f, 8f))
                press()
                moveTo(Offset(108f, 8f))
                release()
            }
            waitForIdle()
            assertTrue(requests.isEmpty())
            title.requestFocus().assertIsFocused()
            mainClock.autoAdvance = false
            fun frames(count: Int) = List(count) {
                mainClock.advanceTimeByFrame()
                waitForIdle()
                nextTop()
            }
            title.performKeyInput { pressKey(Key.Spacebar) }
            val opening = frames(8)
            onNodeWithTag("tool-output-thinking").assertExists()
            assertTrue(opening.last() > initial, "$initial -> $opening")
            title.assertIsFocused().performKeyInput { pressKey(Key.NumPadEnter) }
            val closing = frames(20)
            assertTrue(closing.distinct().size > 2, "$opening -> $closing")
            assertEquals(initial, closing.last())
            preview.assertIsDisplayed()
            assertEquals(origin, title.fetchSemanticsNode().boundsInRoot)
            assertEquals(listOf(true, false), requests)
            mainClock.autoAdvance = true
        }

    @Test fun liveWrapsContinueThroughDisclosureAndCompletion() = runDesktopComposeUiTest(320, 680) {
        val start = "A long paragraph with several automatic line breaks. ".repeat(3)
        var value by mutableStateOf(start)
        var receiving by mutableStateOf(true)
        setContent {
            AuroraTheme(ThemeMode.AuroraDark) {
                AuroraThinking(value, streaming = receiving, markdown = false)
            }
        }
        val preview = onNodeWithTag("tool-preview-thinking")
        val document = onNodeWithText("A long paragraph", substring = true, useUnmergedTree = true)
        fun layout(): TextLayoutResult {
            val results = mutableListOf<TextLayoutResult>()
            document.performSemanticsAction(SemanticsActions.GetTextLayoutResult) { assertTrue(it(results)) }
            return results.single()
        }
        val lines = layout()
        assertTrue(lines.lineCount > 2)
        val top = preview.fetchSemanticsNode().boundsInRoot.top
        assertEquals(top, document.fetchSemanticsNode().positionInRoot.y + lines.getLineTop(lines.lineCount - 2), 1f)
        mainClock.autoAdvance = false
        runOnUiThread { value += "New words in the collapsed preview. ".repeat(3) }
        mainClock.advanceTimeBy(64)
        val partial = layout().layoutInput.text.text
        assertTrue(partial.length in start.length + 1 until value.length)
        preview.performClick()
        mainClock.advanceTimeBy(32)
        val opened = layout().layoutInput.text.text
        assertTrue(opened.startsWith(partial) && opened.length < value.length)
        mainClock.advanceTimeBy(640)
        val output = onNodeWithTag("tool-output-thinking")
        output.assertIsDisplayed()
        val firstHeight = output.fetchSemanticsNode().size.height
        val previous = value
        runOnUiThread { value += "New words in the expanded document. ".repeat(3) }
        mainClock.advanceTimeBy(64)
        assertTrue(layout().layoutInput.text.length in previous.length + 1 until value.length)
        mainClock.advanceTimeBy(640)
        assertTrue(output.fetchSemanticsNode().size.height > firstHeight)
        runOnUiThread { receiving = false }
        mainClock.advanceTimeBy(450)
        output.assertIsDisplayed()
        assertEquals(value, layout().layoutInput.text.text)
        onNodeWithTag("tool-thinking").performClick()
        mainClock.advanceTimeBy(440)
        assertEquals(top, document.fetchSemanticsNode().positionInRoot.y, 1f)
        assertEquals(layout().getLineBottom(1), preview.fetchSemanticsNode().boundsInRoot.height, 1f)
        mainClock.autoAdvance = true
    }

    @Test fun anEmptyFirstPacketStillAnimatesTheFirstBurst() = runDesktopComposeUiTest(320, 360) {
        var value by mutableStateOf("")
        setContent { AuroraTheme(ThemeMode.AuroraLight) { AuroraThinking(value, streaming = true) } }
        onNodeWithTag("tool-thinking").assertIsNotEnabled()
        onNodeWithTag("tool-preview-thinking").assertDoesNotExist()
        mainClock.autoAdvance = false
        runOnUiThread { value = "First burst with many tokens. ".repeat(5).trimEnd() }
        mainClock.advanceTimeBy(80)
        onNodeWithTag("tool-thinking").assertHasClickAction()
        val layouts = mutableListOf<TextLayoutResult>()
        onNodeWithText("First", substring = true, useUnmergedTree = true)
            .performSemanticsAction(SemanticsActions.GetTextLayoutResult) { assertTrue(it(layouts)) }
        assertTrue(layouts.single().layoutInput.text.length in 1 until value.length)
        mainClock.advanceTimeBy(800)
        onNodeWithText(value, useUnmergedTree = true).assertIsDisplayed()
        mainClock.autoAdvance = true
    }
}
