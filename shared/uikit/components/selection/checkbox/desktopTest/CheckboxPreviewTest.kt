@file:OptIn(androidx.compose.ui.test.ExperimentalTestApi::class)
@file:Suppress("DEPRECATION")

package ru.aequicor

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.asSkiaBitmap
import androidx.compose.ui.platform.ClipboardManager
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.*
import androidx.compose.ui.test.v2.runDesktopComposeUiTest
import androidx.compose.ui.text.AnnotatedString
import java.io.File
import kotlin.test.*
import org.jetbrains.skia.Image
import ru.aequicor.uikit.gallery.GalleryCatalog
import ru.aequicor.uikit.gallery.WorkbenchScreen
import ru.aequicor.uikit.theme.*
import ru.aequicor.uikit.tokens.AuroraStrings
import ru.aequicor.uikit.tokens.GalleryLanguage
import ru.aequicor.uikit.tokens.LocalGalleryLanguage

class CheckboxPreviewTest {
    private val entry = GalleryCatalog.requireById("checkbox")

    @Test
    fun liveValueUpdatesSelectorAndCopiedCode() = runDesktopComposeUiTest(1280, 980) {
        val clipboard = object : ClipboardManager {
            var contents: AnnotatedString? = null
            override fun getText() = contents
            override fun setText(annotatedString: AnnotatedString) { contents = annotatedString }
        }
        setContent {
            CompositionLocalProvider(LocalClipboardManager provides clipboard) {
                AuroraTheme(ThemeMode.AuroraLight) {
                    WorkbenchScreen(entry, {})
                }
            }
        }
        val control = onNode(hasAnyAncestor(hasTestTag("live-preview")) and isToggleable())
        val picker = onNodeWithTag("preview-state")
        val initial = picker.fetchSemanticsNode().boundsInRoot
        picker.performClick()
        onNodeWithTag("preview-state-option-2").performClick()
        picker.assertTextEquals(AuroraStrings.CheckboxMixed.ru)
        control.performMouseInput { click(center) }
        control.assertIsOn()
        picker.assertTextEquals(AuroraStrings.CheckboxOn.ru)
        assertEquals(initial, picker.fetchSemanticsNode().boundsInRoot)
        onNodeWithTag("edit-label").performTextReplacement("Файлы \"А\"")
        val panel = hasAnyAncestor(hasTestTag("property-editor"))
        onNode(hasText("Код") and panel and SemanticsMatcher.keyIsDefined(SemanticsProperties.Selected)).performClick()
        val code = onNodeWithTag("component-code").fetchSemanticsNode().config[SemanticsProperties.Text].single().text
        assertContains(code, "var checked by remember { mutableStateOf(true) }")
        assertContains(code, "var mixed by remember { mutableStateOf(false) }")
        assertContains(code, """label = "Файлы \"А\""""")
        onNode(hasContentDescription(AuroraStrings.Copy.ru) and panel).performClick()
        runOnIdle { assertEquals(code, clipboard.contents?.text) }
    }

    @Test
    fun selectionSurvivesLanguageAndThemeChangesInBothLayouts() {
        for (width in listOf(320, 1280)) runDesktopComposeUiTest(width, 1000) {
            var language by mutableStateOf(GalleryLanguage.Default)
            var theme by mutableStateOf(ThemeMode.AuroraLight)
            setContent {
                CompositionLocalProvider(LocalGalleryLanguage provides language) {
                    AuroraTheme(theme) {
                        Box(Modifier.fillMaxSize().background(Aurora.colors.background)) {
                            WorkbenchScreen(entry, {}, compact = width == 320)
                        }
                    }
                }
            }
            val control = onNode(hasAnyAncestor(hasTestTag("live-preview")) and isToggleable())
            control.performClick()
            val folder = File("build/visual-check/checkbox").apply { mkdirs() }
            for (mode in ThemeMode.entries) {
                runOnIdle { theme = mode }
                for (locale in GalleryLanguage.entries) {
                    runOnIdle { language = locale }
                    control.assertIsOn().assertTextEquals(AuroraStrings.CheckboxFiles.resolve(locale))
                    onNodeWithTag("preview-state").assertTextEquals(AuroraStrings.CheckboxOn.resolve(locale))
                    assertTrue(entry.matches("AuroraCheckbox", locale))
                    for (alias in entry.page.searchAliases.resolve(locale).split(" ")) {
                        assertTrue(entry.matches(alias, locale), "$locale $alias")
                    }
                    if (locale == GalleryLanguage.Russian || locale == GalleryLanguage.German) {
                        Image.makeFromBitmap(captureToImage().asSkiaBitmap()).use { image ->
                            checkNotNull(image.encodeToData()).use { png ->
                                folder.resolve("$width-$mode-${locale.code}.png").writeBytes(png.bytes)
                            }
                        }
                    }
                }
            }
        }
    }
}
