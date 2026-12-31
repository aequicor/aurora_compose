@file:OptIn(androidx.compose.ui.test.ExperimentalTestApi::class, androidx.compose.ui.ExperimentalComposeUiApi::class)

package ru.aequicor.chat

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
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
import androidx.compose.ui.graphics.asSkiaBitmap
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.test.*
import androidx.compose.ui.test.v2.runDesktopComposeUiTest
import androidx.compose.ui.unit.dp
import java.awt.datatransfer.DataFlavor
import java.awt.datatransfer.Transferable
import java.io.File
import kotlin.test.*
import kotlin.time.Duration
import org.jetbrains.skia.EncodedImageFormat
import org.jetbrains.skia.Image
import ru.aequicor.uikit.chat.*
import ru.aequicor.uikit.components.ai_chat.AuroraWorkHistory
import ru.aequicor.uikit.components.ai_chat.items.AuroraToolCall
import ru.aequicor.uikit.theme.*
import ru.aequicor.uikit.tokens.AuroraMotion
import ru.aequicor.uikit.tokens.AuroraSpacing
import ru.aequicor.uikit.tokens.AuroraStrings as S
import ru.aequicor.uikit.tokens.GalleryLanguage
import ru.aequicor.uikit.tokens.LocalGalleryLanguage

class ToolCallTest {
    @Test fun titlesAlreadyNamingAnOperationNeverGainASecondLabel() = runDesktopComposeUiTest(880, 280) {
        val names = mapOf(
            ToolKind.Read to S.ChatToolRead,
            ToolKind.Edit to S.ChatToolEdit,
            ToolKind.Delete to S.ChatToolDelete,
            ToolKind.Move to S.ChatToolMove,
            ToolKind.Search to S.ChatToolSearch,
            ToolKind.Execute to S.ChatToolCommand,
            ToolKind.Think to S.ChatToolReason,
            ToolKind.Fetch to S.ChatToolFetch,
            ToolKind.SwitchMode to S.ChatToolSwitchMode,
            ToolKind.Other to S.ChatTool,
        )
        assertEquals(ToolKind.entries.toSet(), names.keys)
        var language by mutableStateOf(GalleryLanguage.Default)
        var event by mutableStateOf(ToolEvent("op", "", WorkStatus.Completed))
        setContent {
            CompositionLocalProvider(LocalGalleryLanguage provides language) {
                AuroraTheme(ThemeMode.AuroraLight) { AuroraToolCall(event, false, {}) }
            }
        }
        fun title(text: String) = onNodeWithText(text, useUnmergedTree = true)
        for (locale in GalleryLanguage.entries) for ((kind, text) in names) {
            val operation = text.resolve(locale)
            val full = "$operation · build.gradle.kts"
            runOnIdle {
                language = locale
                event = event.copy(kind = kind, title = full)
            }
            if (kind == ToolKind.Think) {
                title(operation).assertIsDisplayed()
                title(full).assertDoesNotExist()
            } else title(full).assertIsDisplayed()
            title("$operation ·").assertDoesNotExist()
        }
        for (source in listOf("  DELETE — Удаление: cache.tmp ", "Удаление · Удаление · cache.tmp",
            "Удаление УДАЛЕНИЕ cache.tmp", "Удаление - delete • Удаление | cache.tmp")) {
            runOnIdle {
                language = GalleryLanguage.Russian
                event = event.copy(kind = ToolKind.Delete, title = source)
            }
            title("Удаление ·").assertIsDisplayed()
            title("cache.tmp").assertIsDisplayed()
            title(source).assertDoesNotExist()
        }
        for (source in listOf("Проверка · Удаление файла", "Delete: tmp", "УДАЛЕНИЕ • tmp", "Löschen | tmp")) {
            runOnIdle { event = event.copy(title = source) }
            title(source).assertIsDisplayed()
            title("Удаление ·").assertDoesNotExist()
        }
        for (path in listOf("delete-me.kt", "delete.txt", "delete/src/App.kt", "deleted.txt")) {
            runOnIdle { event = event.copy(title = path) }
            title(path).assertIsDisplayed()
            title("Удаление ·").assertIsDisplayed()
        }
        val command = "command -v git"
        runOnIdle {
            event = event.copy(kind = ToolKind.Execute, title = "Команда · git",
                content = listOf(ToolContent.Console("\n$command\ngit status")))
        }
        title(command).assertIsDisplayed()
        title("Команда ·").assertDoesNotExist()
        title("Команда · git").assertDoesNotExist()
    }

    @Test fun titlesUseExplicitFileNamesAndTheFirstNonblankCommandLine() = runDesktopComposeUiTest(780, 220) {
        val diff = ToolContent.Diff("+val ready = true", path = "C:\\project\\src\\Settings.kt")
        var event by mutableStateOf(ToolEvent("change", "Edit", WorkStatus.Completed, ToolKind.Edit, listOf(diff)))
        setContent {
            AuroraTheme(ThemeMode.AuroraLight) { AuroraToolCall(event, false, {}) }
        }
        fun title(text: String) = onNodeWithText(text, useUnmergedTree = true)
        title("Settings.kt").assertIsDisplayed()
        val path = "src/commonMain/settings/App.kt"
        runOnIdle { event = event.copy(title = path) }
        title(path).assertIsDisplayed()
        val heading = "${S.ChatToolEdit.ru} · App.kt"
        runOnIdle { event = event.copy(title = heading) }
        title(heading).assertIsDisplayed()
        title("${S.ChatToolEdit.ru} ·").assertDoesNotExist()
        val file = ChatFile("item", "src/main/Notes.kt", "text/plain")
        for (kind in listOf(ToolKind.Move, ToolKind.Read, ToolKind.Delete)) {
            runOnIdle { event = event.copy(kind = kind, title = "", content = listOf(ToolContent.File(file))) }
            title("Notes.kt").assertIsDisplayed()
        }
        val console = ToolContent.Console("\r\n  \ngradle check\nexit", "Command output")
        runOnIdle { event = event.copy(kind = ToolKind.Execute, title = "Build", content = listOf(console)) }
        title("gradle check").assertIsDisplayed()
        title("Command output").assertDoesNotExist()
        runOnIdle { event = event.copy(content = listOf(console.copy(command = "  "))) }
        title("Build").assertIsDisplayed()
    }

    @Test fun shortAndLongAgentTitlesKeepAlignmentAcrossThemes() {
        val titles = mapOf(
            ToolKind.Read to "shared/uikit/components/ai_chat/items/tool_call/commonMain/ToolLabels.kt",
            ToolKind.Edit to "Settings.kt",
            ToolKind.Delete to "legacy.kt",
            ToolKind.Move to "old.kt → new.kt",
            ToolKind.Search to "ToolContent",
            ToolKind.Execute to "gradle check",
            ToolKind.Think to "Анализ структуры проекта",
            ToolKind.Fetch to "developer.android.com",
            ToolKind.SwitchMode to "Планирование",
            ToolKind.Other to "Проверка окружения",
        )
        for (theme in ThemeMode.entries) runDesktopComposeUiTest(440, 320) {
            setContent {
                AuroraTheme(theme) {
                    Column(Modifier.fillMaxSize().background(Aurora.colors.background)) {
                        for ((kind, title) in titles) {
                            val status = if (kind == ToolKind.Delete) WorkStatus.Failed else WorkStatus.Completed
                            AuroraToolCall(ToolEvent(kind.acp, title, status, kind), false, {})
                        }
                    }
                }
            }
            val title = onNodeWithText(titles.getValue(ToolKind.Read), useUnmergedTree = true)
            val start = title.fetchSemanticsNode().boundsInRoot.topLeft
            onNodeWithTag("tool-read").performMouseInput { moveTo(center) }
            mainClock.advanceTimeBy(400)
            assertEquals(start, title.fetchSemanticsNode().boundsInRoot.topLeft)
            onNodeWithTag("tool-status-read", useUnmergedTree = true).assertIsDisplayed()
            val capture = Image.makeFromBitmap(captureToImage().asSkiaBitmap())
            File("build/visual-check").apply { mkdirs() }.resolve("tool-call-kinds-$theme.png")
                .writeBytes(capture.encodeToData(EncodedImageFormat.PNG)!!.bytes)
        }
    }

    @Test fun nestedCallAndOutputKeepTheNumberWithItsUnit() {
        val event = ToolEvent("measure", "Проверить макет на 320 dp", WorkStatus.Completed,
            content = listOf(ToolContent.Text("320 dp")))
        val other = ToolEvent("report", "Отчёт", WorkStatus.Completed)
        val step = WorkStep("tests", "Запуск тестов", WorkStatus.Completed, listOf(event, other), "Done")
        for (theme in ThemeMode.entries) runDesktopComposeUiTest(320, 600) {
            setContent {
                AuroraTheme(theme) {
                    // A 320 dp gallery page has a 256 dp preview inside its gutters.
                    AuroraWorkHistory(listOf(step), Modifier.width(256.dp), expanded = true)
                }
            }
            onNodeWithTag("step-tests").performClick()
            val title = onNodeWithText(event.title, useUnmergedTree = true)
            val call = onNodeWithTag("tool-measure")
            val idle = call.fetchSemanticsNode().boundsInRoot
            title.assertSingleLine(event.title)
            call.performMouseInput { moveTo(center) }
            mainClock.advanceTimeBy(480)
            assertEquals(idle, call.fetchSemanticsNode().boundsInRoot)
            title.assertSingleLine(event.title)
            call.performClick()
            onNodeWithText("320 dp", useUnmergedTree = true).assertIsDisplayed().assertSingleLine("320 dp")
        }
    }

    @Test fun arrowAndKeyboardRequestExternalStateWithoutRenderingOutput() = runDesktopComposeUiTest(540, 200) {
        var expanded by mutableStateOf(false)
        val changes = mutableListOf<Boolean>()
        val event = ToolEvent("call", "check", WorkStatus.Completed, content = listOf(ToolContent.Text("hidden output")))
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

    @Test fun narrowFailureKeepsStatusInSemanticsAndDragDoesNotToggle() = runDesktopComposeUiTest(320, 340) {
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
        row.assert(SemanticsMatcher.expectValue(SemanticsProperties.StateDescription, S.ChatStatusError.ru))
        val status = onNodeWithTag("tool-status-call", useUnmergedTree = true)
        status.assertDoesNotExist()
        row.performMouseInput { moveTo(center) }
        status.assertIsDisplayed()
        val title = onNodeWithText(event.title, useUnmergedTree = true)
        val bounds = title.assertIsDisplayed().fetchSemanticsNode().boundsInRoot
        title.assertSingleLine(event.title)
        row.performTouchInput { click() }
        runOnIdle { enabled = true }
        assertEquals(bounds.topLeft, title.fetchSemanticsNode().boundsInRoot.topLeft)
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

    @Test fun scaledTitlesKeepSourceAndOneLineOnHover() = runDesktopComposeUiTest(1280, 640) {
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
            title.assertSingleLine(event.title)
            val origin = title.fetchSemanticsNode().boundsInRoot.topLeft
            val before = row.fetchSemanticsNode().boundsInRoot
            row.performMouseInput { moveTo(center) }
            mainClock.advanceTimeBy(500)
            title.assertSingleLine(event.title)
            assertEquals(origin, title.fetchSemanticsNode().boundsInRoot.topLeft)
            assertEquals(before, row.fetchSemanticsNode().boundsInRoot)
        }
    }

    @Test fun allKindsKeepTheFullSourceAndOnlyThinkingHidesTheHoverStatus() = runDesktopComposeUiTest(320, 240) {
        val source = "shared/uikit/components/ai_chat/items/tool_call/commonMain/AuroraToolCall.kt"
        var kind by mutableStateOf(ToolKind.Read)
        setContent {
            AuroraTheme(ThemeMode.AuroraLight) {
                AuroraToolCall(ToolEvent("long", source, WorkStatus.Failed, kind), false, {})
            }
        }
        val row = onNodeWithTag("tool-long")
        val title = onNodeWithText(source, useUnmergedTree = true)
        val status = onNodeWithTag("tool-status-long", useUnmergedTree = true)
        for (type in ToolKind.entries) {
            runOnIdle { kind = type }
            onRoot().performMouseInput { moveTo(Offset(1f, 220f)) }
            mainClock.advanceTimeBy(400)
            val bounds = row.fetchSemanticsNode().boundsInRoot
            status.assertDoesNotExist()
            if (type == ToolKind.Think) {
                title.assertDoesNotExist()
                onNodeWithText(S.ChatToolReason.ru, useUnmergedTree = true).assertSingleLine(S.ChatToolReason.ru)
            } else title.assertWiderThanViewport(source)
            row.performMouseInput { moveTo(center) }
            mainClock.advanceTimeBy(400)
            if (type == ToolKind.Think) {
                status.assertDoesNotExist()
                title.assertDoesNotExist()
                onNodeWithText(S.ChatToolReason.ru, useUnmergedTree = true).assertSingleLine(S.ChatToolReason.ru)
            } else {
                status.assertIsDisplayed()
                title.assertWiderThanViewport(source)
            }
            assertEquals(bounds, row.fetchSemanticsNode().boundsInRoot)
        }
    }

    @Test fun selectionCopiesTheOriginalSpaces() = runDesktopComposeUiTest(540, 240) {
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

    private fun SemanticsNodeInteraction.assertWiderThanViewport(source: String) {
        val text = assertSingleLine(source)
        assertTrue(text.size.width > fetchSemanticsNode().boundsInRoot.width)
    }

    private fun SemanticsNodeInteraction.assertSingleLine(source: String): TextLayoutResult {
        val layouts = mutableListOf<TextLayoutResult>()
        performSemanticsAction(SemanticsActions.GetTextLayoutResult) { assertTrue(it(layouts)) }
        val result = layouts.single()
        assertEquals(source, result.layoutInput.text.text)
        assertEquals(1, result.lineCount)
        assertFalse(result.isLineEllipsized(0))
        assertFalse(result.hasVisualOverflow)
        return result
    }
}
