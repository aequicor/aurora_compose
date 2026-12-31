@file:OptIn(androidx.compose.ui.test.ExperimentalTestApi::class)

package ru.aequicor.chat

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.*
import androidx.compose.ui.test.v2.runDesktopComposeUiTest
import androidx.compose.ui.unit.dp
import kotlin.test.*
import kotlin.time.Duration
import ru.aequicor.uikit.components.ai_chat.items.AuroraThinking
import ru.aequicor.uikit.theme.*
import ru.aequicor.uikit.tokens.AuroraMotion

class ThinkingTest {
    private val body = "One **note**\nTwo\nThree\nFour\nFive"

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
        onNodeWithTag("tool-preview-thinking").assertDoesNotExist()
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
            onNodeWithTag("tool-thinking").assertIsNotEnabled()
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
}
