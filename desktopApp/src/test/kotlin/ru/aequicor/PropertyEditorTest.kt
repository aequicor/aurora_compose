@file:OptIn(androidx.compose.ui.test.ExperimentalTestApi::class)

package ru.aequicor

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.asSkiaBitmap
import androidx.compose.ui.test.*
import androidx.compose.ui.test.v2.runDesktopComposeUiTest
import java.io.File
import kotlin.test.Test
import kotlin.test.assertTrue
import org.jetbrains.skia.Image
import ru.aequicor.uikit.gallery.*
import ru.aequicor.uikit.theme.*
import ru.aequicor.uikit.tokens.AuroraStrings

class PropertyEditorTest {
    private fun DesktopComposeUiTest.save(name: String) {
        val bitmap = Image.makeFromBitmap(captureToImage().asSkiaBitmap())
        File("build/visual-check/playground").apply { mkdirs() }.resolve("$name.png")
            .writeBytes(bitmap.encodeToData()!!.bytes)
    }

    @Test
    fun menuEditsUpdateRealTriggerAndPresets() {
        for (width in listOf(320, 1280)) runDesktopComposeUiTest(width = width, height = 990) {
            setContent {
                AuroraTheme(if (width == 320) ThemeMode.AuroraDark else ThemeMode.AuroraLight) {
                    Box(Modifier.fillMaxSize().background(Aurora.colors.background)) {
                        WorkbenchScreen(GalleryCatalog.requireById("dropdown-menu"), {}, compact = width == 320)
                    }
                }
            }
            val trigger = onNodeWithTag("menu-trigger")
            val style = onNodeWithTag("edit-style")
            val selector = onNodeWithTag("preview-state")
            val disabled = onNodeWithTag("edit-disabled")
            val panel = hasAnyAncestor(hasTestTag("property-editor"))
            selector.assert(panel)
            val selectorBounds = selector.fetchSemanticsNode().boundsInRoot
            for (tag in listOf("edit-text", "edit-style")) {
                val control = onNodeWithTag(tag).fetchSemanticsNode().boundsInRoot
                assertTrue(control.left == selectorBounds.left && control.right == selectorBounds.right, tag)
            }
            fun start(tag: String) = onNodeWithTag(tag, useUnmergedTree = true).fetchSemanticsNode().boundsInRoot.left
            assertTrue(start("value-text-text") == start("value-switch-disabled"))
            val preview = onNodeWithTag("preview-canvas").fetchSemanticsNode().boundsInRoot
            val controls = onNodeWithTag("property-editor").fetchSemanticsNode().boundsInRoot
            if (width == 320) {
                assertTrue(preview.left == controls.left && preview.right == controls.right)
            } else {
                assertTrue(preview.top == controls.top && preview.bottom == controls.bottom)
                val footer = onNodeWithTag("preview-size").fetchSemanticsNode().boundsInRoot
                assertTrue(kotlin.math.abs(footer.center.y - disabled.fetchSemanticsNode().boundsInRoot.center.y) <= 1)
            }
            onNodeWithTag("preview-reset").assert(panel)
            onNodeWithText("Код").assert(panel)
            onNodeWithTag("edit-open").assertDoesNotExist()
            onNodeWithTag("edit-text").performTextReplacement("Файл")
            trigger.assertTextEquals("Файл")
            style.performClick()
            onNodeWithTag("edit-style-2").performClick()
            selector.assertTextEquals("С линией")
            disabled.performTouchInput { click() }
            trigger.assertIsNotEnabled()
            selector.assertTextEquals("Отключено")
            disabled.performClick()
            trigger.assertIsEnabled()
            trigger.performClick()
            onNode(hasText("Мой аккаунт") and hasAnyAncestor(isPopup())).assertIsDisplayed()
            selector.assertTextEquals("Открыто с линией")
            onNode(hasText("Профиль") and hasAnyAncestor(isPopup())).performClick()
            selector.assertTextEquals("С линией")
            save("menu-$width")
            onNodeWithText("Код").performClick()
            onNodeWithTag("edit-text").assertDoesNotExist()
            onNode(hasContentDescription("Копировать") and panel).assertIsDisplayed()
            onNodeWithText("Спецификация").assertExists()
            save("code-$width")
            trigger.assertTextEquals("Файл")
            onNodeWithText("Свойства").performClick()
            onNodeWithTag("edit-text").assertTextContains("Файл")
            onNodeWithTag("preview-reset").performClick()
            trigger.assertTextEquals("Параметры")
            style.assertTextEquals("Outlined")
            selector.assertTextEquals("Закрыто")
        }
    }

    @Test
    fun fieldEditsFlowInBothDirections() = runDesktopComposeUiTest(width = 1080, height = 960) {
        setContent {
            AuroraTheme(ThemeMode.AuroraLight) {
                WorkbenchScreen(GalleryCatalog.requireById("prefix-text-field"), {})
            }
        }
        val live = hasAnyAncestor(hasTestTag("live-preview"))
        val value = onNodeWithTag("edit-value")
        val input = onAllNodes(hasSetTextAction() and live)[0]
        value.performTextReplacement("site.ru")
        input.assertTextContains("site.ru")
        input.performTextReplacement("example.org")
        value.assertTextContains("example.org")
        onNodeWithTag("edit-label").performTextReplacement("Домен")
        onNodeWithTag("edit-prefix").performTextReplacement("www.")
        onNode(hasText("Домен") and live).assertIsDisplayed()
        onNodeWithTag("edit-errorText").performTextReplacement("Проверьте адрес")
        onNode(hasText("Проверьте адрес") and live).assertIsDisplayed()
        onNode(hasText("www.") and live).assertIsDisplayed()
        onNodeWithTag("edit-enabled").performClick()
        onNodeWithTag("preview-state").assertTextEquals("Отключено")
        onNodeWithTag("preview-reset").performClick()
        onNodeWithTag("edit-prefix").assertTextContains("https://")
    }

    @Test
    fun titleAndReferenceEndWithSearchableKeywords() = runDesktopComposeUiTest(width = 1280, height = 940) {
        setContent { TestGallery() }
        onNodeWithTag("section-Components").onChildAt(0).performScrollTo().performClick()
        onNodeWithTag("catalog-Components").performScrollToNode(hasTestTag("catalog-card-dropdown-menu"))
        onNodeWithTag("catalog-card-dropdown-menu").performClick()
        onNodeWithContentDescription("Русский").performClick()
        onNodeWithTag("toolbar-title").assertTextEquals("Выпадающее меню | DropdownMenu")
        save("dropdown-ru")
        val sections = listOf(AuroraStrings.Specification, AuroraStrings.Tokens,
            AuroraStrings.Api, AuroraStrings.Related, AuroraStrings.SearchKeywords)
        val positions = sections.map { onNodeWithText(it.ru).fetchSemanticsNode().positionInRoot.y }
        assertTrue(positions.zipWithNext().all { (a,b) -> a < b })
        onNodeWithText(AuroraStrings.Previous.ru).assertDoesNotExist()
        onNodeWithText(AuroraStrings.Next.ru).assertDoesNotExist()
        val keyword = onNodeWithTag("keyword-дропдаун").performScrollTo().assertIsDisplayed()
        save("reference-ru")
        keyword.performClick()
        onNodeWithTag("catalog-search").assertTextContains("дропдаун")
        onNode(hasText("Выпадающее меню") and isSelected()).assertIsDisplayed()
    }
}
