@file:OptIn(androidx.compose.ui.test.ExperimentalTestApi::class)

package ru.aequicor

import androidx.compose.foundation.layout.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.asSkiaBitmap
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.*
import androidx.compose.ui.test.v2.runDesktopComposeUiTest
import androidx.compose.ui.unit.dp
import org.jetbrains.skia.EncodedImageFormat
import org.jetbrains.skia.Image
import ru.aequicor.uikit.components.AnimatedCollapsingItems
import ru.aequicor.uikit.gallery.GalleryCatalog
import ru.aequicor.uikit.gallery.initialComponentId
import ru.aequicor.uikit.icons.AuroraIcons
import ru.aequicor.uikit.theme.*
import java.io.File
import kotlin.test.*

class CollapsingItemsTest {
    private fun DesktopComposeUiTest.save(name: String) {
        waitForIdle()
        val png = Image.makeFromBitmap(captureToImage().asSkiaBitmap()).encodeToData(EncodedImageFormat.PNG)!!
        File("build/visual-check").apply { mkdirs() }.resolve("sidebar-$name.png").writeBytes(png.bytes)
    }

    @Test
    fun keyboardAndReversal() = runDesktopComposeUiTest(width = 360, height = 280) {
        var choice by mutableStateOf("First")
        setContent {
            AuroraTheme(ThemeMode.AuroraLight) {
                Column(Modifier.width(256.dp)) {
                    AnimatedCollapsingItems("Group", AuroraIcons.User, listOf("First", "Second", "Third"),
                        itemLabel = { it }, onSelect = { choice = it }, selectedItem = choice)
                    Spacer(Modifier.size(8.dp).testTag("after"))
                }
            }
        }
        val header = onNodeWithText("Group")
        val first = onNodeWithText("First")
        val second = onNodeWithText("Second")
        fun bottom() = onNodeWithTag("after").fetchSemanticsNode().boundsInRoot.top
        first.assertDoesNotExist()
        assertEquals(36f, bottom())
        header.requestFocus()
        header.performKeyInput { pressKey(Key.DirectionRight) }
        header.assert(SemanticsMatcher.expectValue(SemanticsProperties.StateDescription, "Развёрнуто"))
        first.assertIsSelected()
        assertEquals(140f, bottom())
        header.performKeyInput { pressKey(Key.Tab) }
        first.assertIsFocused().performKeyInput { pressKey(Key.Tab) }
        second.assertIsFocused().performKeyInput { pressKey(Key.Enter) }
        second.assertIsSelected().performKeyInput { pressKey(Key.Escape) }
        header.assertIsFocused()
        first.assertDoesNotExist()
        header.performKeyInput { pressKey(Key.Spacebar) }
        second.assertIsSelected()
        mainClock.autoAdvance = false
        header.performMouseInput { moveTo(center); press(); release() }
        mainClock.advanceTimeBy(64)
        val partial = bottom()
        assertTrue(partial > 36 && partial < 140, "Expected an intermediate height: $partial")
        header.performMouseInput { press(); release() }
        mainClock.advanceTimeBy(800)
        assertEquals(140f, bottom())
        second.assertIsSelected()
    }

    @Test
    fun controlledAndReduced() = runDesktopComposeUiTest(width = 300, height = 300) {
        val open = mutableStateOf(false)
        var request: Boolean? = null
        setContent {
            AuroraTheme(ThemeMode.AuroraDark) {
                Column {
                    AnimatedCollapsingItems("Fixed", AuroraIcons.Home, listOf("Item"),
                        itemLabel = { it }, onSelect = {}, expanded = open.value,
                        reduceMotion = true, onExpandedChange = { request = it })
                    AnimatedCollapsingItems("Empty", AuroraIcons.Tasks, emptyList<String>(),
                        itemLabel = { it }, onSelect = {})
                }
            }
        }
        onNodeWithText("Empty").assertIsNotEnabled()
        val header = onNodeWithText("Fixed")
        header.performTouchInput { click() }
        assertEquals(true, request)
        onNodeWithText("Item").assertDoesNotExist()
        mainClock.autoAdvance = false
        runOnUiThread { open.value = true }
        mainClock.advanceTimeBy(48)
        val mid = onNodeWithText("Item").fetchSemanticsNode().boundsInRoot
        mainClock.advanceTimeBy(300)
        assertEquals(mid, onNodeWithText("Item").fetchSemanticsNode().boundsInRoot)
    }

    @Test
    fun groupRailAndSearch() = runDesktopComposeUiTest(width = 1280, height = 930) {
        setContent { TestGallery() }
        val components = onNodeWithText("Components")
        components.performMouseInput { click() }
        onNodeWithTag("catalog-Components").assertIsDisplayed()
        onNodeWithTag("catalog-card-colors").assertDoesNotExist()
        save("components-grid")
        onNodeWithTag("catalog-card-animated-collapsing-items").performMouseInput { click() }
        save("expanded")
        val preview = hasAnyAncestor(hasTestTag("live-preview"))
        onNode(hasText("Tasks") and preview).performClick()
        onNode(hasText("Recent activity") and preview).assertIsDisplayed()
        onNode(hasText("Today") and preview).assertIsDisplayed()
        onNodeWithTag("preview-state").assertTextEquals("Both expanded")
        save("both-open")
        onNode(hasText("People") and preview).performClick()
        onNode(hasText("Recent activity") and preview).assertDoesNotExist()
        onNodeWithTag("preview-state").assertTextEquals("Tasks expanded")
        onNode(hasText("Today") and hasAnyAncestor(hasTestTag("live-preview"))).performClick().assertIsSelected()
        val search = onNodeWithTag("catalog-search")
        search.performTextInput("plain text")
        onNodeWithText("Plain Text Field").assertExists()
        search.performTextClearance()
        onNodeWithText("Dropdown Menu").assertExists()
        search.performKeyInput { withKeyDown(Key.CtrlLeft) { pressKey(Key.B) } }
        onNodeWithContentDescription("Expand sidebar").assertExists()
        onNodeWithTag("catalog-search").assertDoesNotExist()
        onNodeWithText("Dropdown Menu").assertDoesNotExist()
        save("rail")
        val motion = onNodeWithContentDescription("Motion")
        motion.performMouseInput { moveTo(center) }
        mainClock.advanceTimeBy(600)
        save("hint")
        motion.performClick()
        onNodeWithTag("catalog-Motion").assertIsDisplayed()
        onNode(hasText("Motion principles") and hasAnyAncestor(hasTestTag("section-Motion")))
            .assertIsDisplayed()
        onNode(hasText("Motion principles") and hasAnyAncestor(hasTestTag("catalog-Motion")))
            .assertIsDisplayed()
        onNodeWithText("Dropdown Menu").assertExists()
        onNodeWithContentDescription("Collapse group Components").assertExists()
        onNodeWithContentDescription("Collapse group Motion").assertExists()
        onNodeWithContentDescription("Collapse sidebar").performClick()
        onNodeWithContentDescription("Search catalog").performClick()
        search.assertIsFocused()
        onAllNodesWithText("Motion principles").onFirst().assertExists()
        onNodeWithContentDescription("Dark theme").performClick()
        save("dark")
    }

    @Test
    fun groupToggleIsIndependentOfNavigation() = runDesktopComposeUiTest(width = 1280, height = 920) {
        setContent { TestGallery() }
        val latest = GalleryCatalog.requireById(assertNotNull(initialComponentId))
        val detail = onNodeWithTag("toolbar-title").assertTextEquals(latest.toolbarTitle.en)
        detail.assertIsDisplayed()
        onNodeWithContentDescription("Collapse group Components").performMouseInput { click() }
        detail.assertIsDisplayed()
        onNodeWithContentDescription("Expand group Components").assertExists()
        val header = onNodeWithTag("section-Components").onChildAt(0)
        header.requestFocus()
        header.performKeyInput { pressKey(Key.Enter) }
        val grid = onNodeWithTag("catalog-Components")
        grid.assertIsDisplayed()
        detail.assertDoesNotExist()
        header.assertIsSelected().performKeyInput { pressKey(Key.Tab) }
        onNodeWithContentDescription("Collapse group Components").assertIsFocused()
            .performKeyInput { pressKey(Key.Spacebar) }
        grid.assertIsDisplayed()
        onNodeWithContentDescription("Expand group Components").performTouchInput { click() }
        onNodeWithContentDescription("Collapse group Components").assertExists()
        grid.performScrollToNode(hasTestTag("catalog-card-plain-text-field"))
        onNodeWithTag("catalog-card-plain-text-field").performScrollTo().performClick()
        onNode(hasText("Plain Text Field") and isSelected()).assertExists()
        onNodeWithText("Home").performScrollTo().assertIsDisplayed().performClick()
        onNodeWithTag("catalog-all").assertIsDisplayed()
    }

    @Test
    fun drawerSelectionAndReopen() = runDesktopComposeUiTest(width = 390, height = 860) {
        setContent { TestGallery() }
        val menu = onNodeWithContentDescription("Open menu")
        menu.performTouchInput { click() }
        onNodeWithText("Components").performTouchInput { click() }
        onNodeWithTag("catalog-search").assertDoesNotExist()
        onNodeWithTag("catalog-Components").assertIsDisplayed()
        save("compact-grid")
        onNodeWithTag("catalog-card-animated-collapsing-items").performTouchInput { click() }
        onNodeWithTag("catalog-search").assertDoesNotExist()
        onNode(hasText("People") and hasAnyAncestor(hasTestTag("live-preview"))).assertExists()
        menu.performClick()
        onAllNodesWithText("Animated Collapsing Items").onLast().assertIsSelected()
        save("compact")
    }

    @Test
    fun shortcutFromIdleRestoresTheOpenGroup() = runDesktopComposeUiTest(width = 1050, height = 920) {
        setContent { TestGallery() }
        val root = onRoot()
        mainClock.autoAdvance = false
        root.performKeyInput { withKeyDown(Key.CtrlLeft) { pressKey(Key.B) } }
        mainClock.advanceTimeBy(96)
        save("fold-mid")
        mainClock.autoAdvance = true
        onNodeWithContentDescription("Expand sidebar").assertExists()
        mainClock.autoAdvance = false
        root.performKeyInput { withKeyDown(Key.MetaLeft) { pressKey(Key.B) } }
        mainClock.advanceTimeBy(96)
        save("unfold-mid")
        mainClock.autoAdvance = true
        onNodeWithContentDescription("Collapse sidebar").assertExists()
        val latest = GalleryCatalog.requireById(assertNotNull(initialComponentId))
        onNode(hasText(latest.page.title.en) and isSelected()).assertExists()
    }
}
