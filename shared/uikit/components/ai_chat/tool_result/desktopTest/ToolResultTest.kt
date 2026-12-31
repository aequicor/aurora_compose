@file:OptIn(androidx.compose.ui.test.ExperimentalTestApi::class, androidx.compose.ui.ExperimentalComposeUiApi::class)

package ru.aequicor.chat

import androidx.compose.foundation.layout.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.platform.ClipEntry
import androidx.compose.ui.platform.Clipboard
import androidx.compose.ui.platform.LocalClipboard
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.*
import androidx.compose.ui.test.v2.runDesktopComposeUiTest
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.unit.dp
import java.awt.datatransfer.DataFlavor
import java.awt.datatransfer.Transferable
import kotlin.math.abs
import kotlin.test.*
import kotlin.time.Duration
import ru.aequicor.uikit.chat.*
import ru.aequicor.uikit.components.ai_chat.AuroraToolResult
import ru.aequicor.uikit.theme.*
import ru.aequicor.uikit.tokens.AuroraMotion
import ru.aequicor.uikit.tokens.AuroraStrings as S

class ToolResultTest {
    @Test fun controlledOutputAndReasoningReverseWithoutMovingTheirTitles() {
        for ((width, top) in listOf(320 to 12, 540 to 270)) {
            for (kind in listOf(ToolKind.Command, ToolKind.Reasoning)) runDesktopComposeUiTest(width, 640) {
                val text = (1..7).joinToString("\n") { "Line $it" }
                val event = ToolEvent("job", "Review", WorkStatus.Completed, text, tool = kind)
                var expanded by mutableStateOf(false)
                val requests = mutableListOf<Boolean>()
                setContent {
                    AuroraTheme(ThemeMode.AuroraLight) {
                        Column {
                            Spacer(Modifier.height(top.dp))
                            AuroraToolResult(event, expanded = expanded, onExpandedChange = { requests += it })
                            Spacer(Modifier.fillMaxWidth().height(4.dp).testTag("after-result"))
                        }
                    }
                }
                val heading = onNodeWithTag("tool-job")
                val output = onNodeWithTag("tool-output-job")
                val origin = heading.fetchSemanticsNode().boundsInRoot
                val preview = onNodeWithTag("tool-preview-job")
                if (kind == ToolKind.Reasoning) preview.performClick()
                else heading.requestFocus().performKeyInput { pressKey(Key.Enter) }
                assertEquals(listOf(true), requests)
                output.assertDoesNotExist()
                mainClock.autoAdvance = false
                fun snapshot(): Int {
                    val bounds = onNodeWithTag("tool-result").fetchSemanticsNode().boundsInRoot
                    assertEquals(origin, heading.fetchSemanticsNode().boundsInRoot)
                    assertEquals(bounds.bottom, onNodeWithTag("after-result").fetchSemanticsNode().boundsInRoot.top)
                    return bounds.height.toInt()
                }
                fun frames(n: Int) = List(n) {
                    mainClock.advanceTimeByFrame()
                    waitForIdle()
                    snapshot()
                }
                val closed = snapshot()
                runOnIdle { expanded = true }
                val opening = frames(7)
                heading.performClick()
                assertEquals(listOf(true, false), requests)
                runOnIdle { expanded = false }
                val closing = frames(20)
                assertEquals(closed, closing.last())
                runOnIdle { expanded = true }
                val full = frames(20)
                val delta = full.last() - closed
                assertTrue(delta > 0 && opening.last() in (closed + 1) until full.last(), "$opening / $full")
                assertTrue(closing.distinct().size > 3)
                assertTrue(full.zipWithNext().all { (a, b) -> b >= a }, "$kind $full")
                assertTrue((opening + closing + full).zipWithNext().all { (a, b) -> abs(b - a) < delta * .45 })
                onAllNodesWithTag("tool-output-job").assertCountEquals(1)
                output.assertIsDisplayed()
                mainClock.autoAdvance = true
            }
        }
    }

    @Test fun newIdentityResetsLocalStateAndEmptyOutputExplainsItself() = runDesktopComposeUiTest(320, 400) {
        var event by mutableStateOf(ToolEvent("first", "Run", WorkStatus.Completed))
        setContent {
            AuroraTheme(ThemeMode.AuroraDark, motion = AuroraMotion(normal = Duration.ZERO, fast = Duration.ZERO)) {
                AuroraToolResult(event)
            }
        }
        onNodeWithTag("tool-first").performTouchInput { click() }
        onNodeWithText(S.ChatNoData.ru).assertIsDisplayed()
        onNodeWithTag("copy-output-first").assertIsNotEnabled()
        runOnIdle { event = event.copy(details = "Ready") }
        onNodeWithText("Ready").assertIsDisplayed()
        onNodeWithTag("copy-output-first").assertIsEnabled()
        runOnIdle { event = event.copy(id = "second") }
        onNodeWithTag("tool-output-second").assertDoesNotExist()
        onNodeWithTag("tool-second").assertHasClickAction()
        runOnIdle { event = event.copy(details = "", tool = ToolKind.Reasoning) }
        onNodeWithTag("tool-second").assert(SemanticsMatcher.keyNotDefined(SemanticsActions.OnClick))
    }

    @Test fun monochromeDiffRetainsSemanticColorsAndCopiesTheSource() {
        for (mode in ThemeMode.entries) runDesktopComposeUiTest(420, 360) {
            val source = "- val retries = 1\n+ val retries = 3"
            val event = ToolEvent("edit", "Settings.kt", WorkStatus.Failed, source, OutputKind.Diff, tool = ToolKind.Edit)
            val copies = mutableListOf<String>()
            setContent {
                val native = LocalClipboard.current
                val probe = remember(native) {
                    object : Clipboard by native {
                        override suspend fun setClipEntry(clipEntry: ClipEntry?) {
                            val data = checkNotNull(clipEntry?.nativeClipEntry as? Transferable)
                            copies += data.getTransferData(DataFlavor.stringFlavor) as String
                        }
                    }
                }
                CompositionLocalProvider(LocalClipboard provides probe) {
                    AuroraTheme(mode, palette = AuroraPalette.Monochrome) {
                        AuroraToolResult(event, expanded = true)
                    }
                }
            }
            onNodeWithTag("tool-status-edit", useUnmergedTree = true).assertIsDisplayed()
            val layouts = mutableListOf<TextLayoutResult>()
            onNodeWithTag("chat-code-body", useUnmergedTree = true)
                .performSemanticsAction(SemanticsActions.GetTextLayoutResult) { it(layouts) }
            val text = layouts.single().layoutInput.text
            assertEquals(source, text.text)
            val removed = text.spanStyles.first { it.start == 0 }.item.color
            val added = text.spanStyles.first { it.start == source.indexOf('+') }.item.color
            assertTrue(removed.red > removed.green && added.green > added.red)
            val copy = onNodeWithTag("copy-output-edit")
            copy.performClick()
            copy.assert(SemanticsMatcher.expectValue(SemanticsProperties.StateDescription, S.ChatCopied.ru))
            assertEquals(listOf(source), copies)
            mainClock.advanceTimeBy(2000)
            copy.assert(SemanticsMatcher.keyNotDefined(SemanticsProperties.StateDescription))
        }
    }
}
