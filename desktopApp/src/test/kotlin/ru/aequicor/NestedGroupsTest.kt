@file:OptIn(androidx.compose.ui.test.ExperimentalTestApi::class)

package ru.aequicor

import androidx.compose.ui.graphics.asSkiaBitmap
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.test.*
import androidx.compose.ui.test.v2.runDesktopComposeUiTest
import java.io.File
import kotlin.test.Test
import kotlin.test.assertTrue
import org.jetbrains.skia.Image

class NestedGroupsTest {
    private val fields = "Components/text-fields"

    /** The newest component can belong to any group. Set up the branch under test explicitly. */
    private fun DesktopComposeUiTest.openFields() {
        val label = "Expand group Text fields"
        if (onAllNodesWithContentDescription(label).fetchSemanticsNodes().isNotEmpty()) {
            onNodeWithContentDescription(label).performScrollTo().performClick()
        }
        onNodeWithContentDescription("Collapse group Text fields").assertExists()
    }

    private fun DesktopComposeUiTest.save(name: String) {
        val png = Image.makeFromBitmap(captureToImage().asSkiaBitmap()).encodeToData()!!
        File("build/visual-check/groups").apply { mkdirs() }.resolve("$name.png").writeBytes(png.bytes)
    }

    @Test
    fun sectionsStayOpenWhileSortingAndNavigating() = runDesktopComposeUiTest(width = 1280, height = 1020) {
        setContent { TestGallery() }
        val components = onNodeWithTag("section-Components")
        val widgets = onNodeWithTag("section-Composer")
        openFields()
        val ai = onAllNodesWithContentDescription("Collapse group AI-chat")
        if (ai.fetchSemanticsNodes().isNotEmpty()) ai[0].performScrollTo().performClick()
        onNodeWithContentDescription("Collapse group Text fields").performScrollTo().performClick()
        onNodeWithContentDescription("Expand group Widgets").performScrollTo().performMouseInput { click() }
        fun checkOrder(section: String, vararg names: String) {
            val positions = names.map { name ->
                onNode(hasText(name) and hasAnyAncestor(hasTestTag("section-$section")))
                    .assertIsDisplayed().fetchSemanticsNode().boundsInRoot.top
            }
            assertTrue(positions.zipWithNext().all { (a, b) -> a < b }, names.joinToString())
        }
        checkOrder("Components", "Animated Collapsing Items", "Badge", "Button", "Card", "Dropdown Menu", "Text fields")
        checkOrder("Composer", "Address field", "Templates", "WebView screen")
        widgets.onChildAt(0).performClick()
        onNodeWithTag("catalog-Composer").assertIsDisplayed()
        save("both-en")
        onNodeWithContentDescription("Русский").performClick()
        checkOrder("Components", "Выпадающее меню", "Карточка", "Кнопка", "Метка", "Сворачиваемые пункты", "Текстовые поля")
        checkOrder("Composer", "Поле адреса", "Шаблоны", "Экран с WebView")
        val cards = listOf("address-field", "templates", "reader-screen").map {
            onNodeWithTag("catalog-tile-$it").fetchSemanticsNode().boundsInRoot
        }
        assertTrue(cards.zipWithNext().all { (a, b) -> a.top < b.top || a.top == b.top && a.left < b.left })
        save("both-ru")
        onNodeWithTag("catalog-card-templates").performClick()
        onNodeWithContentDescription("Свернуть группу Виджеты").assertExists()
        onNodeWithContentDescription("Свернуть группу Компоненты").assertExists()
        val search = onNodeWithTag("catalog-search")
        search.performTextInput("виджеты")
        components.assertDoesNotExist()
        onNodeWithContentDescription("Свернуть группу Виджеты").performClick()
        search.performTextClearance()
        onNodeWithContentDescription("Свернуть группу Виджеты").assertExists()
        onNodeWithContentDescription("Свернуть группу Компоненты").performClick()
        onNodeWithContentDescription("Развернуть группу Компоненты").assertExists()
        onNode(hasText("Шаблоны") and isSelected()).assertIsDisplayed()
    }

    @Test
    fun floatingLabelBelongsToOutlinedInTheGridAndSidebar() = runDesktopComposeUiTest(width = 1280, height = 1040) {
        setContent { TestGallery() }
        openFields()
        onNodeWithContentDescription("Русский").performClick()
        onNodeWithTag("section-Components").onChildAt(0).performScrollTo().performClick()
        onNodeWithContentDescription("Свернуть группу Текстовые поля").assertExists()
        val outlined = "group-$fields/outlined"
        val plain = "group-$fields/plain"
        onNodeWithTag(plain).onChildAt(0).performScrollTo().performClick()
        onNodeWithTag("catalog-$fields/plain").assertIsDisplayed()
        onNodeWithTag("catalog-card-floating-text-field").assertDoesNotExist()
        onNodeWithTag("catalog-card-plain-text-field").assertIsDisplayed()
        onNodeWithTag("catalog-card-plain-text-area").assertIsDisplayed()
        onNodeWithTag("catalog-card-filled-text-field").assertDoesNotExist()
        onNodeWithTag("catalog-card-search-text-field").assertDoesNotExist()
        save("plain-fields")

        onNodeWithTag(outlined).onChildAt(0).performScrollTo().performClick()
        val grid = onNodeWithTag("catalog-$fields/outlined")
        grid.performScrollToNode(hasTestTag("catalog-card-floating-text-field"))
        onNodeWithTag("catalog-card-floating-text-field").performClick()
        val floating = onNode(hasText("С плавающей подписью") and isSelected())
        floating.assert(hasAnyAncestor(hasTestTag(outlined))).assertIsDisplayed()
        onNodeWithTag(plain).onChildAt(0).assertTextContains("2")
        onNodeWithTag(outlined).onChildAt(0).assertTextContains("6")
        save("floating-outlined")
        onNodeWithContentDescription("Свернуть группу С контуром").performClick()
        floating.assertDoesNotExist()
        onNodeWithTag("toolbar-title").assertTextEquals("С плавающей подписью | FloatingTextField")
    }

    @Test
    fun filledGroupContainsTheFilledFieldAndSearch() = runDesktopComposeUiTest(width = 1280, height = 1040) {
        setContent { TestGallery() }
        openFields()
        onNodeWithContentDescription("Русский").performClick()
        onNodeWithTag("section-Components").onChildAt(0).performScrollTo().performClick()
        onNodeWithContentDescription("Свернуть группу Текстовые поля").assertExists()
        val filled = "group-$fields/filled"
        onNodeWithTag(filled).onChildAt(0).assertTextContains("С заливкой").assertTextContains("2")
            .performScrollTo().performClick()
        onNodeWithTag("catalog-$fields/filled").assertIsDisplayed()
        onNodeWithTag("catalog-card-filled-text-field").assertIsDisplayed()
        onNodeWithTag("catalog-card-search-text-field").assertIsDisplayed()
        onNodeWithTag("catalog-card-plain-text-field").assertDoesNotExist()
        save("filled-fields")
        onNodeWithTag("catalog-card-search-text-field").performClick()
        onNode(hasText("Поиск с подсказками") and isSelected())
            .assert(hasAnyAncestor(hasTestTag(filled))).assertIsDisplayed()
        onNodeWithTag("toolbar-title").assertTextEquals("Поиск с подсказками | SearchTextField")
    }

    @Test
    fun titleOpensGridAndArrowsOnlyChangeTheirBranch() = runDesktopComposeUiTest(width = 1280, height = 960) {
        setContent { TestGallery() }
        onNodeWithTag("section-Components").onChildAt(0).performClick()
        val heading = onNodeWithTag("group-$fields").onChildAt(0)
        heading.performScrollTo().performMouseInput { click() }
        onNodeWithTag("catalog-$fields").assertIsDisplayed()
        onNodeWithTag("catalog-card-button").assertDoesNotExist()
        save("all")
        val outlinedTitle = hasText("Outlined") and hasAnyAncestor(hasTestTag("catalog-$fields"))
        onNodeWithTag("catalog-$fields").performScrollToNode(hasText("Outlined"))
        onNode(outlinedTitle).performClick()
        onNodeWithTag("catalog-$fields/outlined").assertIsDisplayed()
        onNodeWithTag("catalog-card-outlined-text-area").assertIsDisplayed()
        heading.performClick()
        val underlined = onNodeWithTag("group-$fields/underlined").onChildAt(0)
        underlined.performScrollTo().requestFocus().performKeyInput { pressKey(Key.DirectionRight) }
        underlined.performKeyInput { pressKey(Key.Tab) }
        onNodeWithContentDescription("Collapse group Underlined").assertIsFocused()
            .performKeyInput { pressKey(Key.Tab) }
        onNode(hasText("Underlined Text Area") and hasAnyAncestor(hasTestTag("section-Components")))
            .assertIsFocused().performKeyInput { pressKey(Key.Escape) }
        underlined.assertIsFocused().performKeyInput { pressKey(Key.DirectionLeft) }
        heading.assertIsFocused()
        onNodeWithTag("catalog-$fields").assertIsDisplayed()
        heading.performKeyInput { pressKey(Key.DirectionRight) }
        underlined.performScrollTo().performClick()
        onNodeWithTag("catalog-$fields/underlined").assertIsDisplayed()
        onNodeWithTag("catalog-card-outlined-text-field").assertDoesNotExist()
        onNodeWithTag("catalog-card-underlined-text-area").performClick()
        onNode(hasText("Underlined Text Area") and isSelected()).assertIsDisplayed()
        onNodeWithContentDescription("Русский").performClick()
        onNodeWithText("Текстовые поля").assertIsDisplayed()
        save("underlined-ru")
        val search = onNodeWithTag("catalog-search")
        search.performTextInput("текстовые поля classic")
        onNodeWithTag("group-$fields/underlined").assertDoesNotExist()
        onNodeWithTag("group-$fields/material-classic").assertIsDisplayed()
        val material = onNode(hasText("Поле Material") and hasAnyAncestor(hasTestTag("section-Components")))
        material.assertIsDisplayed()
        save("search")
        search.performTextClearance()
        onNode(hasText("Текстовая область с нижней линией") and isSelected()).assertIsDisplayed()
        material.assertDoesNotExist()
    }

    @Test
    fun compactDrawerRevealsTheSelectedPath() = runDesktopComposeUiTest(width = 320, height = 740) {
        setContent { TestGallery() }
        onNodeWithContentDescription("Dark theme").performClick()
        val menu = onNodeWithContentDescription("Open menu")
        menu.performTouchInput { click() }
        openFields()
        onNodeWithTag("section-Components").onChildAt(0).performScrollTo().assertIsDisplayed().performTouchInput { click() }
        menu.performTouchInput { click() }
        onNodeWithContentDescription("Collapse group Text fields").assertExists()
        onNodeWithContentDescription("Expand group Material Classic").performScrollTo().performTouchInput { click() }
        val area = onNodeWithText("Material Text Area")
        area.performScrollTo().performTouchInput { click() }
        onNodeWithTag("toolbar-title").assertTextEquals("Material Text Area | MaterialTextArea")
        menu.performTouchInput { click() }
        onNode(hasText("Material Text Area") and isSelected()).assertIsDisplayed()
        save("compact-dark")
    }
}
