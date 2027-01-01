@file:OptIn(androidx.compose.ui.test.ExperimentalTestApi::class)

package ru.aequicor.chat

import androidx.compose.runtime.*
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PixelMap
import androidx.compose.ui.graphics.asSkiaBitmap
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.graphics.toPixelMap
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.test.*
import androidx.compose.ui.test.v2.runDesktopComposeUiTest
import androidx.compose.ui.unit.dp
import java.io.File
import kotlin.test.*
import org.jetbrains.skia.Image
import ru.aequicor.uikit.chat.*
import ru.aequicor.uikit.components.ai_chat.*
import ru.aequicor.uikit.components.ai_chat.items.AuroraToolOutput
import ru.aequicor.uikit.theme.Aurora
import ru.aequicor.uikit.theme.AuroraPalette
import ru.aequicor.uikit.theme.AuroraTheme
import ru.aequicor.uikit.theme.ThemeMode
import ru.aequicor.uikit.tokens.AuroraStrings as S

class ChatCodeTest {
    @Test
    fun namedPatchMatchesEditOutputPixelForPixel() {
        val path = "src/config/Settings.kt"
        val patch = "@@ -18,2 +18,3 @@\n val timeout = 15\n- val retries = 1\n+ val retries = 3\n+ val retryDelay = 250"
        val event = ToolEvent("reference", "Settings.kt", WorkStatus.Completed, ToolKind.Edit,
            listOf(ToolContent.Diff(patch, path)))
        for (mode in ThemeMode.entries) runDesktopComposeUiTest(320, 540) {
            var showEdit by mutableStateOf(false)
            setContent {
                AuroraTheme(mode) {
                    if (showEdit) AuroraToolOutput(event)
                    else AuroraChatCode(patch, path = path, language = "patch")
                }
            }
            fun panel(tag: String): PixelMap {
                val image = onNodeWithTag(tag).captureToImage()
                val dir = File("build/visual-check/edit-panels").apply { mkdirs() }
                Image.makeFromBitmap(image.asSkiaBitmap()).use { bitmap ->
                    checkNotNull(bitmap.encodeToData()).use { dir.resolve("$mode-$tag.png").writeBytes(it.bytes) }
                }
                return image.toPixelMap()
            }
            onNodeWithTag("file-path-chat-code").assertTextEquals(path).assertHasNoClickAction()
            onNodeWithTag("added-chat-code").assertTextEquals("+2")
            onNodeWithTag("removed-chat-code").assertTextEquals("−1")
            val code = panel("chat-code")
            runOnIdle { showEdit = true }
            val edit = panel("tool-output-reference")
            assertEquals(edit.width, code.width)
            assertEquals(edit.height, code.height)
            for (y in 0 until edit.height) for (x in 0 until edit.width) {
                if (edit[x, y] != code[x, y]) fail("Different pixel at ($x, $y) in $mode")
            }
        }
    }

    @Test
    fun onlyChangedCharactersGetTheStrongerTint() {
        val patch = listOf(
            "--- a/sample.kt", "+++ b/sample.kt", "@@ -10,3 +10,4 @@",
            "-capture(mode, bounds)", "+capture(mode, bounds, injector)",
            "-send(id, flag)", "+send(id)",
            "-run(1, same, 2)", "+run(3, same, 4)", "+extra()",
        ).joinToString("\r\n")
        for (mode in ThemeMode.entries) runDesktopComposeUiTest(480, 360) {
            var add = Color.Unspecified
            var remove = Color.Unspecified
            setContent {
                AuroraTheme(mode) {
                    val colors = Aurora.colors
                    SideEffect { add = colors.diffAddedHighlight; remove = colors.diffRemovedHighlight }
                    AuroraChatCode(patch, language = "diff")
                }
            }
            val node = onNodeWithTag("chat-code-body", useUnmergedTree = true)
            val layouts = mutableListOf<TextLayoutResult>()
            node.performSemanticsAction(SemanticsActions.GetTextLayoutResult) { assertTrue(it(layouts)) }
            val layout = layouts.single()
            assertEquals(patch, layout.layoutInput.text.text)
            val pixels = node.captureToImage().toPixelMap()
            val expected = mutableMapOf<Int, Color>()
            fun expect(part: String, tint: Color) {
                val start = patch.indexOf(part)
                assertTrue(start >= 0)
                for (i in part.indices) expected[start + i] = tint
            }
            expect(", injector", add)
            expect(", flag", remove)
            expected[patch.indexOf("1, same")] = remove
            expected[patch.indexOf("2)")] = remove
            expected[patch.indexOf("3, same")] = add
            expected[patch.indexOf("4)")] = add
            for (i in patch.indices) {
                if (patch[i] == '\r' || patch[i] == '\n') continue
                val center = layout.getBoundingBox(i).center
                val x = center.x.toInt()
                val y = center.y.toInt()
                val tint = (y - 6..y + 6).map { pixels[x, it] }.firstOrNull { it == add || it == remove }
                assertEquals(expected[i], tint, "$mode at index $i in $patch")
            }
        }
    }

    @Test
    fun keyboardCopiesUnmodifiedTextAndReportsCompletion() = runDesktopComposeUiTest(320, 450) {
        val original = "@@ -1 +1 @@\r\n- val retries = 2  \r\n+ val retries = 3\r\n"
        val results = mutableListOf<String>()
        setContent {
            AuroraTheme(ThemeMode.AuroraLight) {
                AuroraChatCode(original, language = "diff", onCopy = { results += it })
            }
        }
        val copy = onNodeWithTag("copy-code")
        copy.requestFocus().performKeyInput { pressKey(Key.Enter) }
        copy.assert(SemanticsMatcher.expectValue(SemanticsProperties.StateDescription, S.ChatCopied.ru))
        runOnIdle { assertEquals(listOf(original), results) }
    }

    @Test
    fun blankDisablesCopyAndFailureCanBeRetried() = runDesktopComposeUiTest(320, 450) {
        var source by mutableStateOf("")
        var attempts = 0
        setContent {
            AuroraTheme(ThemeMode.AuroraLight) {
                AuroraChatCode(source, onCopy = {
                    attempts++
                    if (attempts == 1) error("Clipboard unavailable")
                })
            }
        }

        val copy = onNodeWithTag("copy-code")
        copy.assertIsNotEnabled()
        runOnIdle { source = "println(42)" }
        copy.performClick()
        onNodeWithText(S.ChatClipboardFailed.ru).assertIsDisplayed()
        copy.performClick()
        onNodeWithText(S.ChatClipboardFailed.ru).assertDoesNotExist()
        runOnIdle { assertEquals(2, attempts) }
    }

    @Test
    fun additionsAndRemovalsKeepTheirSurfaceColorsInMonochrome() {
        for (theme in listOf(ThemeMode.AuroraLight, ThemeMode.AuroraDark)) runDesktopComposeUiTest(320, 450) {
            var added = Color.Unspecified
            var removed = Color.Unspecified
            setContent {
                AuroraTheme(theme, palette = AuroraPalette.Monochrome) {
                    val colors = Aurora.colors
                    SideEffect { added = colors.diffAddedSurface; removed = colors.diffRemovedSurface }
                    AuroraChatCode(
                        "@@ -1 +1 @@\r\n- val retries = 2\r\n+ val retries = 3",
                        language = "patch",
                        maxHeight = 90.dp,
                    )
                }
            }
            val pixels = onNodeWithTag("chat-code").captureToImage().toPixelMap()
            val expected = setOf(added.toArgb(), removed.toArgb())
            val observed = buildSet {
                for (y in 0 until pixels.height) {
                    for (x in 0 until pixels.width) {
                        val color = pixels[x, y].toArgb()
                        if (color in expected) add(color)
                    }
                }
            }
            assertNotEquals(added, removed, theme.name)
            assertEquals(expected, observed, theme.name)
            onNodeWithTag("copy-code").assertIsDisplayed()
        }
    }
}
