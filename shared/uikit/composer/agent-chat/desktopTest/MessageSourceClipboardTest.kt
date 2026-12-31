@file:OptIn(androidx.compose.ui.test.ExperimentalTestApi::class, androidx.compose.ui.ExperimentalComposeUiApi::class)

package ru.aequicor.chat

import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.platform.ClipEntry
import androidx.compose.ui.platform.Clipboard
import androidx.compose.ui.platform.LocalClipboard
import androidx.compose.ui.test.*
import androidx.compose.ui.test.v2.runDesktopComposeUiTest
import java.awt.datatransfer.Clipboard as LocalTransfer
import java.awt.datatransfer.DataFlavor
import java.awt.datatransfer.Transferable
import kotlin.test.*
import ru.aequicor.uikit.chat.*
import ru.aequicor.uikit.components.ai_chat.AuroraChatCode
import ru.aequicor.uikit.components.ai_chat.items.AuroraToolOutput
import ru.aequicor.uikit.theme.AuroraTheme
import ru.aequicor.uikit.theme.ThemeMode
import ru.aequicor.uikit.tokens.AuroraStrings as S

/** Inspect the transferable a paste target receives, without touching the user's clipboard. */
class MessageSourceClipboardTest {
    private fun DesktopComposeUiTest.install(content: @Composable () -> Unit): List<Transferable> {
        val transfers = mutableListOf<Transferable>()
        setContent {
            val native = LocalClipboard.current
            val clipboard = remember(native) {
                object : Clipboard by native {
                    override suspend fun setClipEntry(clipEntry: ClipEntry?) {
                        transfers.add(clipEntry?.nativeClipEntry as Transferable)
                    }
                }
            }
            CompositionLocalProvider(LocalClipboard provides clipboard) {
                AuroraTheme(ThemeMode.AuroraLight) { content() }
            }
        }
        return transfers
    }

    private fun Transferable.assertLiteral(expected: String) {
        val local = LocalTransfer("isolated").also { it.setContents(this, null) }
        assertEquals(expected, local.getData(DataFlavor.stringFlavor))
        val formats = local.availableDataFlavors
        assertFalse(formats.any { it.isMimeTypeEqual("text/html") || it.isMimeTypeEqual("text/markdown") })
        assertFalse(isDataFlavorSupported(DataFlavor.selectionHtmlFlavor))
        val best = assertNotNull(DataFlavor.selectBestTextFlavor(formats))
        assertEquals(expected, best.getReaderForText(local.getContents(null)).use { it.readText() })
    }

    @Test fun toolBlocksOfferOnlyTheirOriginalSourceAndMarkdownKeepsRichFormats() =
        runDesktopComposeUiTest(670, 640) {
            val html = "<html><body>Пример & тест</body></html>"
            val diff = "@@ -1 +1 @@\r\n-старое  \r\n+$html\r\n"
            val log = "BUILD ✅\n\t$html\n"
            val command = "printf '%s' '<div>'"
            val cases = listOf(
                ToolContent.Diff(diff) to diff,
                ToolContent.Code(html, "html") to html,
                ToolContent.Console(command, "BUILD ✅").appendOutput("\n\t$html\n") to log,
                ToolContent.Console(command) to command,
                ToolContent.Text("src/index.html") to "src/index.html",
            )
            var block by mutableStateOf<ToolContent>(cases.first().first)
            val output = install {
                AuroraToolOutput(ToolEvent("result", "Report", WorkStatus.Completed, content = listOf(block)))
            }
            for ((value, original) in cases) {
                runOnIdle { block = value }
                onNodeWithTag("copy-output-result").performClick()
                runOnIdle { output.last().assertLiteral(original) }
            }
            val markdown = "**Готово** <script>"
            runOnIdle { block = ToolContent.Markdown(markdown) }
            onNodeWithTag("copy-output-result").performClick()
            runOnIdle {
                val rich = output.last()
                assertEquals(markdown, rich.getTransferData(DataFlavor.stringFlavor))
                assertEquals(markdown, rich.getTransferData(rich.transferDataFlavors.first { it.isMimeTypeEqual("text/markdown") }))
                val fragment = rich.getTransferData(DataFlavor.fragmentHtmlFlavor) as String
                assertContains(fragment, "<strong>Готово</strong>")
                assertFalse("<script>" in fragment)
                assertFalse("StartHTML:" in fragment || "</html>" in fragment.lowercase())
            }
        }

    @Test fun standaloneCodeKeepsUserTagsWithoutAddingAny() = runDesktopComposeUiTest(530, 350) {
        val html = "<html>\n  <body>1 & 2</body>\n</html>"
        val output = install { AuroraChatCode(html, language = "html") }
        onNodeWithTag("copy-code").performClick()
        runOnIdle { output.single().assertLiteral(html) }
    }

    @Test fun contextAndKeyboardSelectionCopyLiteralDiff() = runDesktopComposeUiTest(840, 740) {
        val line = "+ <p>Test</p></html>"
        val event = ToolEvent("diff", "page.html", WorkStatus.Completed, ToolKind.Edit, listOf(ToolContent.Diff(line)))
        val step = WorkStep("change", "Edit", WorkStatus.Completed, listOf(event))
        val answer = AgentMessage("bot", "Done", steps = listOf(step))
        val state = AgentChatState(ChatSnapshot("test", listOf(answer)))
        val output = install { AuroraAgentChat(state, {}, Modifier.fillMaxSize()) }
        onNodeWithTag("message-menu-bot").requestFocus().performKeyInput { pressKey(Key.Enter) }
        onNodeWithText(S.ChatExpandAll.ru).performClick()
        mainClock.advanceTimeBy(800)
        val text = onNodeWithText(line, useUnmergedTree = true)
        text.performMouseInput { rightClick(center) }
        onNodeWithText(S.ChatCopyText.ru).performClick()
        mainClock.advanceTimeBy(480)
        runOnIdle { output.single().assertLiteral(line) }
        text.performMouseInput {
            moveTo(Offset(1f, center.y))
            press()
            moveTo(Offset(width - 1f, center.y))
            release()
        }
        waitForIdle()
        text.performKeyInput { keyDown(Key.CtrlLeft); pressKey(Key.C); keyUp(Key.CtrlLeft) }
        runOnIdle {
            assertEquals(2, output.size)
            output.last().assertLiteral(line)
        }
    }
}
