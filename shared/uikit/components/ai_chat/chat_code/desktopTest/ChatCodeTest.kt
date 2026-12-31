@file:OptIn(androidx.compose.ui.test.ExperimentalTestApi::class)

package ru.aequicor.chat

import androidx.compose.runtime.*
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.graphics.toPixelMap
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.*
import androidx.compose.ui.test.v2.runDesktopComposeUiTest
import androidx.compose.ui.unit.dp
import kotlin.test.*
import ru.aequicor.uikit.components.ai_chat.*
import ru.aequicor.uikit.theme.Aurora
import ru.aequicor.uikit.theme.AuroraPalette
import ru.aequicor.uikit.theme.AuroraTheme
import ru.aequicor.uikit.theme.ThemeMode
import ru.aequicor.uikit.tokens.AuroraStrings as S

class ChatCodeTest {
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
