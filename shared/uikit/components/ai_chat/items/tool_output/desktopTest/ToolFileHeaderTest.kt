@file:OptIn(androidx.compose.ui.test.ExperimentalTestApi::class, androidx.compose.ui.ExperimentalComposeUiApi::class)

package ru.aequicor.chat

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.asSkiaBitmap
import androidx.compose.ui.graphics.toPixelMap
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.platform.ClipEntry
import androidx.compose.ui.platform.Clipboard
import androidx.compose.ui.platform.LocalClipboard
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.test.*
import androidx.compose.ui.test.v2.runDesktopComposeUiTest
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.text.style.TextDecoration
import java.awt.datatransfer.DataFlavor
import java.awt.datatransfer.Transferable
import java.io.File
import kotlin.test.*
import org.jetbrains.skia.Image
import ru.aequicor.uikit.chat.*
import ru.aequicor.uikit.components.ai_chat.auroraToolResult
import ru.aequicor.uikit.components.ai_chat.items.AuroraToolOutput
import ru.aequicor.uikit.theme.*

class ToolFileHeaderTest {
    private val directory = File("build/visual-gate/tool-diff").apply { mkdirs() }

    private fun SemanticsNodeInteraction.layout(): TextLayoutResult {
        val results = mutableListOf<TextLayoutResult>()
        performSemanticsAction(SemanticsActions.GetTextLayoutResult) { assertTrue(it(results)) }
        return results.single()
    }

    private fun save(node: SemanticsNodeInteraction, file: String) {
        Image.makeFromBitmap(node.captureToImage().asSkiaBitmap()).use { image ->
            checkNotNull(image.encodeToData()).use { directory.resolve(file).writeBytes(it.bytes) }
        }
    }

    @Composable
    private fun captureCopies(onCopy: (String) -> Unit): Clipboard {
        val original = LocalClipboard.current
        val current by rememberUpdatedState(onCopy)
        return remember(original) {
            object : Clipboard by original {
                override suspend fun setClipEntry(clipEntry: ClipEntry?) {
                    val value = checkNotNull(clipEntry?.nativeClipEntry as? Transferable)
                    current(value.getTransferData(DataFlavor.stringFlavor) as String)
                }
            }
        }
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
        save(header, "compose.png")
        save(onRoot(), "compose-full.png")
        val file = onNodeWithTag("file-path-patch").assertHasNoClickAction()
        val initial = header.fetchSemanticsNode().boundsInRoot
        file.performMouseInput { moveTo(Offset(12f, center.y)); press() }
        assertEquals(initial, header.fetchSemanticsNode().boundsInRoot)
        file.performMouseInput { release() }
        file.performKeyInput { pressKey(Key.Tab) }
        assertEquals(initial, header.fetchSemanticsNode().boundsInRoot)
        assertNotEquals(TextDecoration.Underline, pathText.layoutInput.style.textDecoration)
        assertTrue(actions.isEmpty())
    }

    @Test fun readPathIsSelectableWithoutOpeningIt() = runDesktopComposeUiTest(320, 390) {
        val path = "src/Settings.kt"
        var copied by mutableStateOf("")
        val actions = mutableListOf<ChatAction>()
        val event = ToolEvent("read", "Чтение · $path", WorkStatus.Completed, ToolKind.Read,
            listOf(ToolContent.Code("val limit = 30", "kotlin")))
        setContent {
            val clipboard = captureCopies { copied = it }
            CompositionLocalProvider(LocalClipboard provides clipboard) {
                AuroraTheme(ThemeMode.AuroraDark) {
                    AuroraToolOutput(event, onAction = { actions.add(it) })
                }
            }
        }
        val file = onNodeWithTag("file-path-read").assertTextEquals(path)
        onNodeWithTag("added-read").assertDoesNotExist()
        onNodeWithTag("ratio-read").assertDoesNotExist()
        save(onNodeWithTag("tool-output-read"), "read.png")
        file.performMouseInput {
            moveTo(Offset(1f, center.y))
            press()
            moveTo(Offset(45f, center.y))
            release()
        }
        file.performKeyInput { withKeyDown(Key.CtrlLeft) { pressKey(Key.C) } }
        waitForIdle()
        assertTrue(actions.isEmpty())
        assertTrue(copied.length in 1 until path.length && path.startsWith(copied), "Selection: $copied")
        file.performMouseInput { click(Offset(12f, center.y)) }
        file.requestFocus().performKeyInput { withKeyDown(Key.CtrlLeft) { pressKey(Key.C) } }
        waitForIdle()
        assertEquals(path, copied)
        assertTrue(actions.isEmpty())
    }

    @Test fun doubleClickSelectsWordAndThirdClickSelectsEntirePath() = runDesktopComposeUiTest(320, 390) {
        val path = "src/config/Settings.kt"
        val actions = mutableListOf<ChatAction>()
        val event = ToolEvent("edit", "Settings.kt", WorkStatus.Completed, ToolKind.Edit,
            listOf(ToolContent.Diff("-old\n+new", path)))
        val copies = mutableListOf<String>()
        setContent {
            val clipboard = captureCopies { copies += it }
            CompositionLocalProvider(LocalClipboard provides clipboard) {
                AuroraTheme(ThemeMode.AuroraLight) {
                    AuroraToolOutput(event, onAction = { actions.add(it) })
                }
            }
        }
        val file = onNodeWithTag("file-path-edit").assertHasNoClickAction()
        val text = onNodeWithText(path, useUnmergedTree = true)
        val origin = text.fetchSemanticsNode().boundsInRoot.topLeft - file.fetchSemanticsNode().boundsInRoot.topLeft
        val point = origin + text.layout().getBoundingBox(path.indexOf("config") + 2).center
        file.performMouseInput { doubleClick(point) }
        file.performKeyInput { withKeyDown(Key.CtrlLeft) { pressKey(Key.C) } }
        waitForIdle()
        assertEquals(listOf("config"), copies)
        file.performMouseInput { advanceEventTime(60); click(point) }
        file.performKeyInput { withKeyDown(Key.CtrlLeft) { pressKey(Key.C) } }
        waitForIdle()
        assertEquals(listOf("config", path), copies)
        assertTrue(actions.isEmpty())
    }

    @Test fun wrappedPathInExpandedEditSelectsBothLines() {
        val path = "src/config/Settings.kt"
        val patch = "@@ -18,2 +18,3 @@\n val timeout = 15\n- val retries = 1\n+ val retries = 3\n+ val retryDelay = 250"
        val event = ToolEvent("example", "Settings.kt", WorkStatus.Completed, ToolKind.Edit,
            listOf(ToolContent.Diff(patch, path)))
        for (theme in ThemeMode.entries) for (width in listOf(256, 560)) runDesktopComposeUiTest(width, 240) {
            val copies = mutableListOf<String>()
            setContent {
                CompositionLocalProvider(LocalClipboard provides captureCopies { copies += it }) {
                    AuroraTheme(theme) {
                        LazyColumn(Modifier.fillMaxWidth().background(Aurora.colors.background)) {
                            auroraToolResult(event, true, { fail("Path click toggled disclosure") },
                                onAction = { fail("Unexpected action: $it") })
                        }
                    }
                }
            }
            val file = onNodeWithTag("file-path-example")
            val text = onNodeWithText(path, useUnmergedTree = true)
            val layout = text.layout()
            if (width == 256) assertTrue(layout.lineCount > 1)
            val origin = text.fetchSemanticsNode().boundsInRoot.topLeft - file.fetchSemanticsNode().boundsInRoot.topLeft
            val point = origin + layout.getBoundingBox(path.indexOf("config") + 2).center
            save(onRoot(), "edit-$theme-$width.png")
            file.performMouseInput { doubleClick(point) }
            save(onRoot(), "word-$theme-$width.png")
            val word = file.captureToImage().toPixelMap()
            file.performMouseInput { advanceEventTime(60); click(point) }
            save(onRoot(), "selected-$theme-$width.png")
            val full = file.captureToImage().toPixelMap()
            val end = origin + layout.getBoundingBox(path.lastIndex).center
            assertTrue((0 until full.height).any { y -> word[end.x.toInt(), y] != full[end.x.toInt(), y] })
            file.performKeyInput { withKeyDown(Key.CtrlLeft) { pressKey(Key.C) } }
            waitForIdle()
            assertEquals(listOf(path), copies)
            onNodeWithTag("tool-output-example").assertIsDisplayed()
        }
    }

    @Test fun dragCanStartInMarginsOnEitherSideOfPath() = runDesktopComposeUiTest(480, 220) {
        val path = "src/config/Settings.kt"
        val event = ToolEvent("wide", "Settings.kt", WorkStatus.Completed, ToolKind.Edit,
            listOf(ToolContent.Diff("-old\n+new", path)))
        val copies = mutableListOf<String>()
        setContent {
            CompositionLocalProvider(LocalClipboard provides captureCopies { copies += it }) {
                AuroraTheme(ThemeMode.AuroraLight) { AuroraToolOutput(event) }
            }
        }
        val file = onNodeWithTag("file-path-wide")
        val text = onNodeWithText(path, useUnmergedTree = true)
        val bounds = file.fetchSemanticsNode().boundsInRoot
        val glyphs = text.fetchSemanticsNode().boundsInRoot
        assertTrue(bounds.left < glyphs.left && bounds.right > glyphs.right)
        assertTrue(bounds.right <= onNodeWithTag("added-wide").fetchSemanticsNode().boundsInRoot.left)
        val split = glyphs.topLeft - bounds.topLeft + text.layout().getCursorRect(4).center
        for (from in listOf(Offset(2f, split.y), Offset(bounds.width - 3f, split.y))) {
            file.performMouseInput {
                advanceEventTime(600)
                moveTo(from)
                press()
                moveTo(split)
                release()
            }
            file.performKeyInput { withKeyDown(Key.CtrlLeft) { pressKey(Key.C) } }
            waitForIdle()
        }
        assertEquals(listOf("src/", "config/Settings.kt"), copies)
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
