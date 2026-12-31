@file:OptIn(androidx.compose.ui.test.ExperimentalTestApi::class, androidx.compose.ui.ExperimentalComposeUiApi::class)

package ru.aequicor.chat

import androidx.compose.foundation.layout.width
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.ClipEntry
import androidx.compose.ui.platform.Clipboard
import androidx.compose.ui.platform.LocalClipboard
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.unit.Density
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.test.*
import androidx.compose.ui.test.v2.runDesktopComposeUiTest
import androidx.compose.ui.unit.dp
import java.awt.datatransfer.DataFlavor
import java.awt.datatransfer.Transferable
import kotlin.test.*
import kotlin.time.Duration
import ru.aequicor.uikit.chat.*
import ru.aequicor.uikit.components.ai_chat.items.AuroraToolCall
import ru.aequicor.uikit.theme.*
import ru.aequicor.uikit.tokens.AuroraMotion
import ru.aequicor.uikit.tokens.AuroraSpacing
import ru.aequicor.uikit.tokens.AuroraStrings as S

class ToolCallTest {
    @Test fun arrowAndKeyboardRequestExternalStateWithoutRenderingOutput() = runDesktopComposeUiTest(540, 200) {
        var expanded by mutableStateOf(false)
        val changes = mutableListOf<Boolean>()
        val event = ToolEvent("call", "check", WorkStatus.Completed, "hidden output")
        setContent {
            AuroraTheme(ThemeMode.AuroraLight) {
                AuroraToolCall(event, expanded, { changes += it })
            }
        }
        val row = onNodeWithTag("tool-call")
        row.performMouseInput { moveTo(center) }
        mainClock.advanceTimeBy(400)
        onNodeWithTag("tool-status-call", useUnmergedTree = true).assertIsDisplayed()
        row.performMouseInput { click(Offset(width - 16f, center.y)) }
        row.requestFocus().performKeyInput { pressKey(Key.Enter) }
        runOnIdle { expanded = true }
        row.assert(SemanticsMatcher.expectValue(SemanticsProperties.StateDescription, "${S.ChatDone.ru} · ${S.Expanded.ru}"))
        row.performKeyInput { pressKey(Key.Spacebar) }
        onNodeWithText("hidden output", useUnmergedTree = true).assertDoesNotExist()
        assertEquals(listOf(true, true, false), changes)
    }

    @Test fun narrowFailureStaysVisibleAndDragDoesNotToggle() = runDesktopComposeUiTest(320, 340) {
        var enabled by mutableStateOf(false)
        var clicks = 0
        val event = ToolEvent("call", "Check layout on a screen at 320 dp", WorkStatus.Failed)
        setContent {
            AuroraTheme(ThemeMode.AuroraDark, spacing = AuroraSpacing(small = 9.dp),
                motion = AuroraMotion(fast = Duration.ZERO, normal = Duration.ZERO)) {
                AuroraToolCall(event, false, { clicks++ }, enabled = enabled)
            }
        }
        val row = onNodeWithTag("tool-call")
        row.assertIsNotEnabled().assert(SemanticsMatcher.keyNotDefined(SemanticsActions.OnClick))
        onNodeWithTag("tool-status-call", useUnmergedTree = true).assertIsDisplayed()
        val title = onNodeWithText(event.title, useUnmergedTree = true)
        val bounds = title.assertIsDisplayed().fetchSemanticsNode().boundsInRoot
        title.assertUnitOnOneLine(event.title)
        row.performTouchInput { click() }
        runOnIdle { enabled = true }
        assertEquals(bounds, title.fetchSemanticsNode().boundsInRoot)
        title.performMouseInput {
            moveTo(Offset(5f, 9f))
            press()
            moveTo(Offset(70f, 9f))
            release()
        }
        waitForIdle()
        assertEquals(0, clicks)
        row.performClick()
        waitForIdle()
        assertEquals(1, clicks)
    }

    @Test fun scaledTitlesKeepSourceSpacesAndUnitsOnHover() = runDesktopComposeUiTest(1280, 640) {
        val event = ToolEvent("measure", "Проверить макет на 320 dp", WorkStatus.Running)
        var width by mutableStateOf(320.dp)
        var fontScale by mutableFloatStateOf(1f)
        setContent {
            CompositionLocalProvider(LocalDensity provides Density(1f, fontScale)) {
                AuroraTheme(ThemeMode.AuroraLight) {
                    AuroraToolCall(event, false, {}, Modifier.width(width))
                }
            }
        }
        val row = onNodeWithTag("tool-measure")
        val title = onNodeWithText(event.title, useUnmergedTree = true)
        for (scale in listOf(1f, 1.6f)) for (size in listOf(320, 380, 420, 1280)) {
            runOnIdle {
                fontScale = scale
                width = size.dp
            }
            onRoot().performMouseInput { moveTo(Offset(1f, 620f)) }
            mainClock.advanceTimeBy(900)
            title.assertUnitOnOneLine(event.title)
            val before = row.fetchSemanticsNode().boundsInRoot
            row.performMouseInput { moveTo(center) }
            mainClock.advanceTimeBy(500)
            title.assertUnitOnOneLine(event.title)
            assertEquals(before, row.fetchSemanticsNode().boundsInRoot)
        }
    }

    @Test fun selectionCopiesTheOriginalSpacesAcrossLines() = runDesktopComposeUiTest(320, 240) {
        val event = ToolEvent("copy", "Проверить макет на 320 dp", WorkStatus.Failed)
        var copied: String? = null
        setContent {
            val system = LocalClipboard.current
            val clipboard = remember(system) {
                object : Clipboard by system {
                    override suspend fun setClipEntry(clipEntry: ClipEntry?) {
                        val content = clipEntry?.nativeClipEntry as? Transferable
                        copied = content?.getTransferData(DataFlavor.stringFlavor) as? String
                    }
                }
            }
            CompositionLocalProvider(LocalClipboard provides clipboard) {
                AuroraTheme(ThemeMode.AuroraLight) {
                    AuroraToolCall(event, false, { fail("A drag should select the title") })
                }
            }
        }
        val title = onNodeWithText(event.title, useUnmergedTree = true)
        title.performMouseInput {
            moveTo(Offset(1f, 7f))
            press()
            moveTo(Offset(width - 1f, height - 4f))
            release()
        }
        waitForIdle()
        title.performKeyInput { pressKey(Key.Copy) }
        runOnIdle { assertEquals(event.title, copied) }
    }

    private fun SemanticsNodeInteraction.assertUnitOnOneLine(source: String) {
        val layouts = mutableListOf<TextLayoutResult>()
        performSemanticsAction(SemanticsActions.GetTextLayoutResult) { assertTrue(it(layouts)) }
        val result = layouts.single()
        assertEquals(source, result.layoutInput.text.text)
        assertEquals(result.getLineForOffset(source.indexOf("320")), result.getLineForOffset(source.lastIndex))
    }
}
