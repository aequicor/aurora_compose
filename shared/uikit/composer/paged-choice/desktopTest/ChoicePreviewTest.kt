@file:OptIn(androidx.compose.ui.test.ExperimentalTestApi::class)
@file:Suppress("DEPRECATION")

package ru.aequicor

import androidx.compose.runtime.*
import androidx.compose.ui.platform.ClipboardManager
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.*
import androidx.compose.ui.test.v2.runDesktopComposeUiTest
import androidx.compose.ui.text.AnnotatedString
import kotlin.test.*
import ru.aequicor.uikit.gallery.GalleryCatalog
import ru.aequicor.uikit.gallery.WorkbenchScreen
import ru.aequicor.uikit.theme.*
import ru.aequicor.uikit.tokens.*

class ChoicePreviewTest {
    @Test
    fun copiedExampleUsesCurrentSelection() {
        for (id in listOf("select", "radio-group", "pagination")) runDesktopComposeUiTest(1280, 980) {
            val entry = GalleryCatalog.requireById(id)
            val clipboard = object : ClipboardManager {
                var contents: AnnotatedString? = null
                override fun getText() = contents
                override fun setText(annotatedString: AnnotatedString) { contents = annotatedString }
            }
            setContent {
                CompositionLocalProvider(LocalClipboardManager provides clipboard,
                    LocalGalleryLanguage provides GalleryLanguage.Russian) {
                    AuroraTheme(ThemeMode.AuroraLight) { WorkbenchScreen(entry, {}) }
                }
            }
            val preview = hasAnyAncestor(hasTestTag("live-preview"))
            when (id) {
                "pagination" -> onNode(hasText("4") and preview).performClick()
                "select" -> {
                    onNode(hasText("PDF") and preview).performClick()
                    onNode(hasText("PNG") and hasAnyAncestor(isPopup())).performClick()
                }
                else -> onNode(hasText("PNG") and preview).performClick()
            }
            val panel = hasAnyAncestor(hasTestTag("property-editor"))
            onNode(hasText("Код") and panel and SemanticsMatcher.keyIsDefined(SemanticsProperties.Selected)).performClick()
            val code = onNodeWithTag("component-code").fetchSemanticsNode().config[SemanticsProperties.Text].single().text
            assertContains(code, if (id == "pagination") "mutableStateOf(4)" else "mutableStateOf<Int?>(2)")
            onNode(hasContentDescription(AuroraStrings.Copy.ru) and panel).performClick()
            runOnIdle { assertEquals(code, clipboard.contents?.text) }
            onNodeWithTag("preview-reset").performClick()
            onNodeWithTag("preview-state").assertTextEquals(if (id == "pagination") "Страница 3" else "PDF")
        }
    }

    @Test
    fun newEntriesAreDiscoverable() {
        for (id in listOf("radio-group", "pagination", "select", "paged-choice")) {
            val entry = GalleryCatalog.requireById(id)
            for (locale in GalleryLanguage.entries) {
                assertTrue(entry.matches(requireNotNull(entry.page.codeName), locale), id)
                for (alias in entry.page.searchAliases.resolve(locale).split(" ")) {
                    assertTrue(entry.matches(alias, locale), "$id $locale $alias")
                }
            }
        }
    }
}
