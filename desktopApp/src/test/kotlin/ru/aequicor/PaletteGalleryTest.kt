@file:OptIn(androidx.compose.ui.test.ExperimentalTestApi::class)

package ru.aequicor

import androidx.compose.runtime.*
import androidx.compose.ui.graphics.toPixelMap
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.test.*
import androidx.compose.ui.test.v2.runDesktopComposeUiTest
import ru.aequicor.chat.chatCapture
import ru.aequicor.chat.scenario
import ru.aequicor.uikit.gallery.*
import ru.aequicor.uikit.theme.*
import ru.aequicor.uikit.tokens.AuroraStrings as S
import ru.aequicor.uikit.tokens.auroraMonochromeLightColors
import ru.aequicor.uikit.tokens.auroraMonochromeDarkColors
import kotlin.math.abs
import kotlin.test.*

class PaletteGalleryTest {
    private class Preferences : GalleryPreferences {
        val saved = mutableMapOf<String, String>()
        override fun read(key: String) = saved[key]
        override fun write(key: String, value: String) { saved[key] = value }
    }

    @Test fun paletteIsIndependentOfLuminanceLanguageAndCurrentDraft() {
        for (width in listOf(320, 1280)) runDesktopComposeUiTest(width = width, height = 960) {
            val preferences = Preferences()
            var generation by mutableIntStateOf(0)
            setContent { key(generation) { UIKitRoot(preferences = preferences) } }
            if (width == 320) onNodeWithContentDescription(S.OpenMenu.ru).performClick()
            onNodeWithTag("catalog-search").performTextInput("AgentChat")
            // The current component can also link to the chat in its related pages.
            onNode(hasText(S.AgentChatTitle.ru) and hasAnyAncestor(hasTestTag("section-Composer"))).performClick()
            waitForIdle()
            val input = onNodeWithTag("chat-input")
            input.performClick().performTextInput("remember me")
            onNodeWithTag("palette-menu").performClick()
            onNodeWithTag("palette-Classic").assertIsSelected()
            onNodeWithTag("palette-Monochrome").performClick()
            waitForIdle()
            assertEquals("monochrome", preferences.saved["palette"])
            onNodeWithContentDescription(S.ThemeLight.ru).assertIsSelected()
            input.assertTextContains("remember me")
            onNodeWithContentDescription(S.ThemeDark.ru).performClick()
            input.assertTextContains("remember me")
            chatCapture("mono-gallery-$width")
            onNodeWithContentDescription("English").performClick()
            input.assertTextContains("remember me")
            runOnIdle { generation++ }
            waitForIdle()
            onNodeWithContentDescription(S.ThemeDark.en).assertIsSelected()
            onNodeWithTag("palette-menu").performClick()
            onNodeWithTag("palette-Monochrome").assertIsSelected()
            onNodeWithTag("palette-Classic").performClick()
            assertEquals("classic", preferences.saved["palette"])
        }
    }

    @Test fun monochromeKeepsOnlyDiffAndErrorsInColor() {
        for (theme in ThemeMode.entries) runDesktopComposeUiTest(width = 760, height = 620) {
            setContent {
                AuroraTheme(theme, palette = AuroraPalette.Monochrome) {
                    AuroraTheme(theme) { GalleryCatalog.requireById("agent-chat").content() }
                }
            }
            waitForIdle()
            chatCapture("monochrome-$theme")
            val map = captureToImage().toPixelMap()
            var colored = 0
            for (y in 0 until map.height step 3) for (x in 0 until map.width step 3) {
                val c = map[x, y]
                if (maxOf(abs(c.red - c.green), abs(c.blue - c.green)) > .009f) colored++
            }
            assertEquals(0, colored, "chromatic UI samples in $theme")
            // Inspect an unoccupied strip spanning the full transcript width. A desaturated
            // wallpaper is neutral too, but its pixels are not one uniform surface.
            val backdrop = if (theme.isDark) auroraMonochromeDarkColors().chatBackdrop
                else auroraMonochromeLightColors().chatBackdrop
            val feed = onNodeWithTag("chat-feed").fetchSemanticsNode().boundsInRoot
            val start = onNodeWithTag("message-result").fetchSemanticsNode().boundsInRoot.bottom.toInt() + 8
            // The feed passes behind the floating editor. Stop before its external shadow.
            val end = onNodeWithTag("chat-composer").fetchSemanticsNode().boundsInRoot.top.toInt() - 20
            assertTrue(end - start >= 64)
            for (y in start until end) for (x in feed.left.toInt() until feed.right.toInt()) {
                assertEquals(backdrop.toArgb(), map[x, y].toArgb(), "Nonuniform background at $x/$y in $theme")
            }
            scenario(18)
            val diff = onNodeWithTag("chat-block-Code").captureToImage().toPixelMap()
            val error = onNodeWithText(S.ChatDiffError.ru).captureToImage().toPixelMap()
            fun pixels(map: androidx.compose.ui.graphics.PixelMap, green: Boolean): Int {
                var total = 0
                for (y in 0 until map.height) for (x in 0 until map.width) {
                    val c = map[x, y]
                    if (if (green) c.green - c.red > .05f else c.red - c.green > .05f) total++
                }
                return total
            }
            assertTrue(pixels(diff, green = true) > 50)
            assertTrue(pixels(diff, green = false) > 50)
            assertTrue(pixels(error, green = false) > 10)
            chatCapture("monochrome-diff-$theme")
        }
    }
}
