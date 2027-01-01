@file:OptIn(androidx.compose.ui.test.ExperimentalTestApi::class, androidx.compose.ui.ExperimentalComposeUiApi::class)

package ru.aequicor.chat

import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.remember
import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.platform.ClipEntry
import androidx.compose.ui.platform.Clipboard
import androidx.compose.ui.platform.LocalClipboard
import androidx.compose.ui.test.*
import androidx.compose.ui.test.v2.runDesktopComposeUiTest
import java.awt.datatransfer.DataFlavor
import java.awt.datatransfer.Transferable
import kotlin.test.*
import ru.aequicor.uikit.chat.*
import ru.aequicor.uikit.components.ai_chat.items.AuroraToolOutput
import ru.aequicor.uikit.theme.AuroraTheme
import ru.aequicor.uikit.theme.ThemeMode
import ru.aequicor.uikit.tokens.AuroraStrings as S

class ToolOutputTest {
    @Test
    fun copiesRawDiffFromStandaloneOutput() = runDesktopComposeUiTest(320, 380) {
        val original = "-val retries = 2\n+val retries = 3"
        val event = mutableStateOf(ToolEvent("settings", "Settings.kt", WorkStatus.Completed,
            ToolKind.Edit, listOf(ToolContent.Diff(original, "Settings.kt"))))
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
                AuroraTheme(ThemeMode.AuroraLight) { AuroraToolOutput(event.value) }
            }
        }
        onNodeWithTag("tool-output-settings").assertIsDisplayed()
        onNodeWithTag("tool-settings").assertDoesNotExist()
        onNodeWithTag("copy-output-settings").performClick()
        runOnIdle {
            assertEquals(original, copied)
            event.value = event.value.copy(kind = ToolKind.Execute,
                content = listOf(ToolContent.Console("git diff", "  \n")))
        }
        onNodeWithText(S.ChatNoData.ru).assertDoesNotExist()
        onNodeWithTag("copy-output-settings").requestFocus().performKeyInput { pressKey(Key.Enter) }
        runOnIdle {
            assertEquals("git diff", copied)
            event.value = event.value.copy(content = listOf(ToolContent.Console(" ")))
        }
        onNodeWithText(S.ChatNoData.ru).assertIsDisplayed()
        onNodeWithTag("copy-output-settings").assertIsNotEnabled()
    }

    @Test
    fun readCaptionSharesOnePanelAndCopiesOnlyTheBody() = runDesktopComposeUiTest(420, 540) {
        val body = "First line\nSecond line"
        val event = mutableStateOf(ToolEvent("read", "Read release report", WorkStatus.Completed,
            ToolKind.Read, listOf(ToolContent.Text("report.md"), ToolContent.Text(body))))
        var copied: String? = null
        setContent {
            val system = LocalClipboard.current
            val clipboard = remember(system) {
                object : Clipboard by system {
                    override suspend fun setClipEntry(clipEntry: ClipEntry?) {
                        val value = clipEntry?.nativeClipEntry as? Transferable
                        copied = value?.getTransferData(DataFlavor.stringFlavor) as? String
                    }
                }
            }
            CompositionLocalProvider(LocalClipboard provides clipboard) {
                AuroraTheme(ThemeMode.AuroraLight) { AuroraToolOutput(event.value) }
            }
        }
        val panel = onNodeWithTag("tool-output-read")
        val initial = panel.fetchSemanticsNode().boundsInRoot
        val caption = onNodeWithText("Файл: report.md").assertIsDisplayed().fetchSemanticsNode().boundsInRoot
        val result = onNodeWithText(body).assertIsDisplayed().fetchSemanticsNode().boundsInRoot
        assertTrue(caption.bottom <= result.top && result.bottom <= initial.bottom)
        assertEquals(caption.left, result.left)
        onNodeWithTag("copy-output-read-1").assertDoesNotExist()
        onNodeWithTag("copy-output-read").performClick()
        runOnIdle {
            assertEquals(body, copied)
            event.value = event.value.copy(detailLabel = "Файл: report.md", content = listOf(ToolContent.Text(body)))
        }
        onNodeWithText("Файл: report.md").assertIsDisplayed()
        assertEquals(initial, panel.fetchSemanticsNode().boundsInRoot)
        runOnIdle {
            event.value = event.value.copy(detailLabel = null,
                content = listOf(ToolContent.Text("A line of text."), ToolContent.Text(body)))
        }
        onNodeWithText("A line of text.").assertExists()
        onNodeWithTag("copy-output-read-1").performClick()
        runOnIdle { assertEquals(body, copied) }
    }

    @Test
    fun emptyOutputShowsStatusAndDisablesCopy() = runDesktopComposeUiTest(320, 380) {
        setContent {
            AuroraTheme(ThemeMode.AuroraDark) {
                AuroraToolOutput(ToolEvent("empty", "Check", WorkStatus.Completed))
            }
        }
        onNodeWithText(S.ChatNoData.ru).assertIsDisplayed()
        onNodeWithTag("copy-output-empty").assertIsNotEnabled()
    }
}
