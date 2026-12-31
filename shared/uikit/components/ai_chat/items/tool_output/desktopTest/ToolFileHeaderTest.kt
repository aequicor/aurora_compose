@file:OptIn(androidx.compose.ui.test.ExperimentalTestApi::class, androidx.compose.ui.ExperimentalComposeUiApi::class)

package ru.aequicor.chat

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.asSkiaBitmap
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.platform.ClipEntry
import androidx.compose.ui.platform.Clipboard
import androidx.compose.ui.platform.LocalClipboard
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.test.*
import androidx.compose.ui.test.v2.runDesktopComposeUiTest
import androidx.compose.ui.text.TextLayoutResult
import java.awt.datatransfer.DataFlavor
import java.awt.datatransfer.Transferable
import java.io.File
import kotlin.test.*
import org.jetbrains.skia.Image
import ru.aequicor.uikit.chat.*
import ru.aequicor.uikit.components.ai_chat.items.AuroraToolOutput
import ru.aequicor.uikit.theme.*

class ToolFileHeaderTest {
    private val directory = File("build/visual-gate/tool-diff").apply { mkdirs() }

    private fun SemanticsNodeInteraction.layout(): TextLayoutResult {
        val results = mutableListOf<TextLayoutResult>()
        performSemanticsAction(SemanticsActions.GetTextLayoutResult) { assertTrue(it(results)) }
        return results.single()
    }

    @Test fun fileDiffAtNaturalScale() = runDesktopComposeUiTest(512, 260) {
        val path = "src/runner.ts"
        val patch = "@@ -18,3 +18,4 @@\n fun runTask() {\n-  run()\n+  val result = run()\n+  return result\n }"
        val event = ToolEvent("patch", "Правка · runner.ts", WorkStatus.Completed, ToolKind.Edit,
            listOf(ToolContent.Diff(patch, path)))
        val actions = mutableListOf<ChatAction>()
        setContent {
            AuroraTheme(ThemeMode.AuroraLight) {
                Box(Modifier.fillMaxSize().background(Aurora.colors.background)) {
                    AuroraToolOutput(event, onAction = { actions.add(it) })
                }
            }
        }
        waitForIdle()
        val header = onNodeWithTag("file-header-patch")
        val added = onNodeWithTag("added-patch").assertTextEquals("+2")
        val removed = onNodeWithTag("removed-patch").assertTextEquals("−1")
        onNodeWithTag("file-path-patch").assertTextEquals(path)
        onNodeWithText(event.title).assertDoesNotExist()
        val pathText = onNodeWithText(path, useUnmergedTree = true).layout()
        val number = added.layout()
        val gap = removed.fetchSemanticsNode().boundsInRoot.left - added.fetchSemanticsNode().boundsInRoot.right
        val sizes = mapOf(
            "header_height" to header.fetchSemanticsNode().size.height,
            "path_line" to pathText.size.height,
            "counter_line" to number.size.height,
            "counter_gap" to gap,
            "counter_size" to number.layoutInput.style.fontSize.value,
            "path_size" to pathText.layoutInput.style.fontSize.value,
        )
        directory.resolve("compose.json").writeText(sizes.entries.joinToString(",", "{", "}") { "\"${it.key}\":${it.value}" })
        fun save(node: SemanticsNodeInteraction, file: String) {
            Image.makeFromBitmap(node.captureToImage().asSkiaBitmap()).use { image ->
                checkNotNull(image.encodeToData()).use { directory.resolve(file).writeBytes(it.bytes) }
            }
        }
        save(header, "compose.png")
        save(onRoot(), "compose-full.png")
        onNodeWithTag("file-path-patch").performMouseInput { click(Offset(12f, center.y)) }
        assertEquals(listOf<ChatAction>(ChatAction.OpenLink(path)), actions)
        onNodeWithTag("file-path-patch").requestFocus().performKeyInput { pressKey(Key.Enter) }
        assertEquals(2, actions.size)
    }

    @Test fun readPathIsSelectableWithoutOpeningIt() = runDesktopComposeUiTest(320, 390) {
        val path = "src/Settings.kt"
        var copied by mutableStateOf("")
        val actions = mutableListOf<ChatAction>()
        val event = ToolEvent("read", "Чтение · $path", WorkStatus.Completed, ToolKind.Read,
            listOf(ToolContent.Code("val limit = 30", "kotlin")))
        setContent {
            val original = LocalClipboard.current
            val clipboard = remember(original) {
                object : Clipboard by original {
                    override suspend fun setClipEntry(clipEntry: ClipEntry?) {
                        val value = checkNotNull(clipEntry?.nativeClipEntry as? Transferable)
                        copied = value.getTransferData(DataFlavor.stringFlavor) as String
                    }
                }
            }
            CompositionLocalProvider(LocalClipboard provides clipboard) {
                AuroraTheme(ThemeMode.AuroraDark) {
                    AuroraToolOutput(event, onAction = { actions.add(it) })
                }
            }
        }
        val link = onNodeWithTag("file-path-read").assertTextEquals(path)
        onNodeWithTag("added-read").assertDoesNotExist()
        onNodeWithTag("ratio-read").assertDoesNotExist()
        Image.makeFromBitmap(onNodeWithTag("tool-output-read").captureToImage().asSkiaBitmap()).use { image ->
            checkNotNull(image.encodeToData()).use { directory.resolve("read.png").writeBytes(it.bytes) }
        }
        link.performMouseInput {
            moveTo(Offset(1f, center.y))
            press()
            moveTo(Offset(45f, center.y))
            release()
        }
        link.performKeyInput { withKeyDown(Key.CtrlLeft) { pressKey(Key.C) } }
        waitForIdle()
        assertTrue(actions.isEmpty())
        assertTrue(copied.length in 1 until path.length && path.startsWith(copied), "Selection: $copied")
        link.performMouseInput { click(Offset(12f, center.y)) }
        link.requestFocus().performKeyInput { withKeyDown(Key.CtrlLeft) { pressKey(Key.C) } }
        waitForIdle()
        assertEquals(path, copied)
        assertEquals(ChatAction.OpenLink(path), actions.single())
    }

    @Test fun noRepeatedDisclosureTitleOrOperation() = runDesktopComposeUiTest(320, 390) {
        val event = ToolEvent("remove", "Удаление · cache.tmp", WorkStatus.Completed,
            ToolKind.Delete, listOf(ToolContent.Text("OK")))
        setContent { AuroraTheme(ThemeMode.AuroraDark) { AuroraToolOutput(event) } }
        onNodeWithText("OK").assertIsDisplayed()
        onNodeWithText("Удаление", substring = true).assertDoesNotExist()
        onNodeWithTag("file-header-remove").assertDoesNotExist()
    }
}
