@file:OptIn(androidx.compose.ui.test.ExperimentalTestApi::class)

package ru.aequicor

import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.ui.graphics.asSkiaBitmap
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.test.*
import androidx.compose.ui.text.rememberTextMeasurer
import ru.aequicor.uikit.theme.Aurora
import ru.aequicor.uikit.theme.AuroraTheme
import ru.aequicor.uikit.theme.ThemeMode
import androidx.compose.ui.test.v2.runDesktopComposeUiTest
import org.jetbrains.skia.EncodedImageFormat
import org.jetbrains.skia.Image
import ru.aequicor.uikit.gallery.*
import ru.aequicor.uikit.tokens.AuroraStrings
import ru.aequicor.uikit.tokens.GalleryLanguage
import java.io.File
import kotlin.test.*

class LocalizationTest {
    private class Settings : GalleryPreferences {
        val data = mutableMapOf<String, String>()
        override fun read(key: String) = data[key]
        override fun write(key: String, value: String) { data[key] = value }
    }

    private fun DesktopComposeUiTest.snapshot(name: String) {
        val image = Image.makeFromBitmap(captureToImage().asSkiaBitmap())
        File("build/visual-check").apply { mkdirs() }.resolve("locale-$name.png")
            .writeBytes(image.encodeToData(EncodedImageFormat.PNG)!!.bytes)
    }

    @Test
    fun translatedControlsFitTheirFixedWidths() = runDesktopComposeUiTest(width = 320, height = 800) {
        val overflow = mutableSetOf<String>()
        setContent {
            AuroraTheme(ThemeMode.AuroraLight) {
                val measurer = rememberTextMeasurer()
                val style = Aurora.typography.label
                fun checkWidth(key: AuroraStrings, available: Int) {
                    for (language in GalleryLanguage.entries) {
                        val text = key.resolve(language)
                        val width = measurer.measure(text, style, softWrap = false).size.width
                        if (width > available) overflow.add("$text ($width > $available)")
                    }
                }
                // Tabs and the reset action share a single row inside the 320 dp viewport.
                for (language in GalleryLanguage.entries) {
                    val labels = listOf(AuroraStrings.PlaygroundProperties, AuroraStrings.CodeTab)
                    val width = labels.sumOf { measurer.measure(it.resolve(language), style, softWrap = false).size.width }
                    val available = 320 - 32 - 24 - 36 - 32
                    if (width > available) overflow.add("$language preview actions ($width > $available)")
                }
                checkWidth(AuroraStrings.SearchCatalog, 192)
                checkWidth(AuroraStrings.SkillsSearch, 168)
                // State selector minus horizontal padding, gap and chevron.
                for (key in listOf(AuroraStrings.PeopleExpanded, AuroraStrings.TasksExpanded, AuroraStrings.BothGroupsExpanded,
                    AuroraStrings.OpenBorderless, AuroraStrings.OpenUnderlined, AuroraStrings.Disabled,
                    AuroraStrings.IconButtonSelected, AuroraStrings.ButtonHovered, AuroraStrings.Collapsed,
                    AuroraStrings.Expanded, AuroraStrings.Review, AuroraStrings.Blocked)) {
                    checkWidth(key, 176 - 16 - 6 - 16)
                }
                // Storyboard controls reserve an additional 20 dp for the play icon.
                checkWidth(AuroraStrings.Play, 108 - 32 - 20)
                checkWidth(AuroraStrings.Pause, 108 - 32)
                checkWidth(AuroraStrings.Replay, 108 - 32)
            }
        }
        waitForIdle()
        assertTrue(overflow.isEmpty(), overflow.joinToString())
    }

    @Test
    fun compactLanguageMenuAndRestart() = runDesktopComposeUiTest(width = 320, height = 800) {
        val settings = Settings()
        val launch = mutableIntStateOf(0)
        setContent { key(launch.intValue) { UIKitRoot(preferences = settings) } }
        onNodeWithTag("language-menu").performTouchInput { click() }
        onNodeWithText("Português").assertIsDisplayed()
        snapshot("menu")
        onNodeWithText("Português").performClick()
        onNodeWithContentDescription("Tema escuro").assertIsDisplayed().performClick()
        assertEquals("pt", settings.read("language"))
        runOnUiThread { launch.intValue++ }
        onNodeWithContentDescription("Tema escuro").assertIsSelected()
        onNodeWithContentDescription("Abrir menu").assertIsDisplayed()
        onNodeWithText("Propriedades").assertIsDisplayed()
        snapshot("compact-pt")
        val trigger = onNodeWithTag("language-menu")
        trigger.requestFocus().performKeyInput { pressKey(Key.Enter) }
        onNodeWithText("Español").performKeyInput { pressKey(Key.Escape) }
        trigger.assertIsFocused()
        assertEquals("pt", settings.read("language"))
        for (language in GalleryLanguage.entries) {
            trigger.performMouseInput { click() }
            onNodeWithText(language.nativeName).assertIsDisplayed().performMouseInput { click() }
            onNodeWithContentDescription(AuroraStrings.ThemeDark.resolve(language)).assertIsSelected()
            onNodeWithText(AuroraStrings.PlaygroundProperties.resolve(language)).assertIsDisplayed()
            if (language == GalleryLanguage.Spanish) snapshot("compact-es")
        }
    }

    @Test
    fun liveSwitchUpdatesCodeAndKeepsThePage() = runDesktopComposeUiTest(width = 1280, height = 900) {
        val settings = Settings()
        setContent { UIKitRoot(preferences = settings) }
        onNodeWithTag("section-Components").onChildAt(0).performScrollTo().assertIsDisplayed().performClick()
        onNodeWithTag("catalog-Components").performScrollToNode(hasTestTag("catalog-card-animated-collapsing-items"))
        onNodeWithTag("catalog-card-animated-collapsing-items").performScrollTo().performClick()
        onNodeWithText("Код").performClick()
        for (language in GalleryLanguage.entries) {
            onNodeWithContentDescription(language.nativeName).assertIsDisplayed().performClick()
            onNodeWithTag("toolbar-title").assertTextEquals("${AuroraStrings.CollapsingItems.resolve(language)} | AnimatedCollapsingItems")
            onNodeWithText("title = \"${AuroraStrings.People.resolve(language)}\"", substring = true).assertExists()
            onNodeWithContentDescription(AuroraStrings.Copy.resolve(language)).assertExists()
            assertEquals(language.code, settings.read("language"))
        }
        onNodeWithContentDescription("Deutsch").performClick()
        onNodeWithText("Eigenschaften").performClick()
        onNodeWithTag("preview-state").assertIsDisplayed()
        snapshot("wide-de")
        onNodeWithTag("preview-state").performClick()
        onNodeWithText("Aufgaben geöffnet").performClick()
        onNodeWithContentDescription("Français").performClick()
        onNodeWithText("Tâches dépliées").assertExists()
        snapshot("wide-fr")
    }
}
