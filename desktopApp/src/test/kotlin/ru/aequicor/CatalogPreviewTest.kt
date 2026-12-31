@file:OptIn(androidx.compose.ui.test.ExperimentalTestApi::class)

package ru.aequicor

import androidx.compose.foundation.layout.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.toPixelMap
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.*
import androidx.compose.ui.test.v2.runDesktopComposeUiTest
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.toSize
import ru.aequicor.uikit.gallery.*
import ru.aequicor.uikit.theme.*
import ru.aequicor.uikit.tokens.AuroraSpacing
import ru.aequicor.uikit.tokens.AuroraStrings
import kotlin.test.*

class CatalogPreviewTest {
    @Test
    fun dottedCanvasSpansTheCardButLeavesTheCaptionClear() = runDesktopComposeUiTest(width = 320, height = 400) {
        var theme by mutableStateOf(ThemeMode.AuroraLight)
        setContent {
            AuroraTheme(theme) {
                Column {
                    ComponentCard(GalleryCatalog.requireById("icon-button"), {})
                    ComponentCard(GalleryCatalog.requireById("outlined-text-area"), {})
                }
            }
        }
        for (mode in ThemeMode.entries) {
            runOnUiThread { theme = mode }
            val tile = onNodeWithTag("catalog-tile-icon-button").captureToImage().toPixelMap()
            val preview = onNodeWithTag("preview-icon-button").fetchSemanticsNode().size
            assertEquals(tile.width, preview.width)
            val background = tile[8, 12]
            // The caption is wider than the button. Both exposed sides should have dots.
            val lastDot = 8 + (tile.width - 10) / 16 * 16
            for (x in listOf(8, lastDot)) {
                assertNotEquals(background, tile[x, 8])
                assertEquals(background, tile[x, 16])
                assertNotEquals(background, tile[x, 24])
            }
            for (y in preview.height + 2 until tile.height - 4) {
                assertEquals(background, tile[8, y])
            }
            val area = onNodeWithTag("preview-outlined-text-area").captureToImage().toPixelMap()
            assertNotEquals(background, area[8, 120])
            assertEquals(background, area[40, 120])
        }
    }

    @Test
    fun cardsWrapAtTheirMeasuredWidthsAndKeepStateOnResize() = runDesktopComposeUiTest(width = 1100, height = 1200) {
        val spacing = AuroraSpacing(large = 12.dp)
        var width by mutableStateOf(1000.dp)
        val cards = GalleryCatalog.bySection(GallerySection.Components).filter { it.page.group == null }
            .sortedWith(compareBy(java.text.Collator.getInstance(java.util.Locale.forLanguageTag("ru"))) { it.page.title.ru })
        setContent {
            AuroraTheme(ThemeMode.AuroraLight, spacing = spacing) {
                CatalogScreen(
                    onOpenComponent = { fail("Unexpected navigation") },
                    modifier = Modifier.width(width),
                    section = GallerySection.Components,
                    compact = true,
                )
            }
        }
        val button = onNode(hasClickAction() and hasAnyAncestor(hasTestTag("preview-button")))
        button.performTouchInput { click() }
        for (size in listOf(1000, 320, 640, 930, 1000)) {
            runOnUiThread { width = size.dp }
            val gap = spacing.large.value
            // A single-column catalogue is taller than the viewport. The clipped rectangle of a
            // fully off-screen tile is Rect.Zero, even when it is correctly measured and placed.
            val tiles = cards.map {
                val tile = onNodeWithTag("catalog-tile-${it.id}").fetchSemanticsNode()
                Rect(tile.positionInRoot, tile.size.toSize())
            }
            var left = gap
            var top = tiles.first().top
            var bottom = top
            for ((index, tile) in tiles.withIndex()) {
                if (left + tile.width > size - gap) {
                    top = bottom + gap
                    left = gap
                }
                assertEquals(left, tile.left, cards[index].id)
                assertEquals(top, tile.top, cards[index].id)
                assertTrue(tile.right <= size - gap && tile.height > 0f)
                left = tile.right + gap
                bottom = maxOf(bottom, tile.bottom)
            }
            val rows = tiles.groupBy { it.top }.values
            assertTrue(rows.maxOf { it.size } - rows.minOf { it.size } <= 1)
            for (row in rows) {
                if (row.size > 1) assertEquals(size - gap, row.last().right)
                assertTrue(row.maxOf { it.width } - row.minOf { it.width } <= 1f)
                assertTrue(row.all { it.height == row.first().height })
            }
            onNodeWithTag("catalog-tile-${cards.last().id}").performScrollTo().assertIsDisplayed()
            onNodeWithTag("catalog-tile-${cards.first().id}").performScrollTo().assertIsDisplayed()
            button.assertTextEquals(AuroraStrings.Done.ru)
        }
    }

    @Test
    fun expandingExamplesLeavesEveryTileInPlace() = runDesktopComposeUiTest(width = 1008, height = 1200) {
        var group by mutableStateOf<GalleryGroup?>(null)
        setContent {
            AuroraTheme(ThemeMode.AuroraLight) {
                key(group) { CatalogScreen({}, section = GallerySection.Components, group = group) }
            }
        }
        fun tiles() = onAllNodes(SemanticsMatcher("catalog tiles") {
            it.config.contains(SemanticsProperties.TestTag) && it.config[SemanticsProperties.TestTag].startsWith("catalog-tile-")
        }).fetchSemanticsNodes().associate { it.config[SemanticsProperties.TestTag] to it.boundsInRoot }

        fun toggle(trigger: SemanticsNodeInteraction, details: SemanticsNodeInteraction, initiallyOpen: Boolean) {
            val initial = tiles()
            assertTrue(initial.size > 1)
            mainClock.autoAdvance = false
            repeat(2) { step ->
                trigger.performClick()
                repeat(32) { frame ->
                    mainClock.advanceTimeByFrame()
                    assertEquals(initial, tiles(), "$group, step $step, frame $frame")
                }
                if ((step == 0) != initiallyOpen) details.assertIsDisplayed() else details.assertDoesNotExist()
            }
            mainClock.autoAdvance = true
        }
        toggle(onNodeWithText(AuroraStrings.People.ru), onNodeWithText(AuroraStrings.RecentActivity.ru), false)
        toggle(onNodeWithText("AuroraCard"), onNodeWithText(AuroraStrings.CardSubtitle.ru, useUnmergedTree = true), false)
        runOnUiThread { group = GalleryCatalog.requireById("todo-list").page.group }
        val todo = hasAnyAncestor(hasTestTag("preview-todo-list"))
        toggle(onNode(hasText(AuroraStrings.TodoList.ru) and todo), onNodeWithText(AuroraStrings.Deploy.ru), true)
    }

    @Test
    fun hoveringTitleOrEmptyCanvasNeverPlaysAnExample() = runDesktopComposeUiTest(width = 360, height = 350) {
        var entry by mutableStateOf(GalleryCatalog.requireById("tooltip"))
        setContent {
            AuroraTheme(ThemeMode.AuroraLight) {
                key(entry.id) {
                    ComponentCard(entry, { fail("Unexpected navigation") }, Modifier.width(304.dp))
                }
            }
        }
        fun pixels(): IntArray {
            val bitmap = onNodeWithTag("catalog-tile-${entry.id}").captureToImage()
            return IntArray(bitmap.width * bitmap.height).also { bitmap.readPixels(it) }
        }
        for (example in GalleryCatalog.components.filter { it.page.spec?.motion != null || it.motionSource != null || it.id == "tooltip" }) {
            runOnUiThread { entry = example }
            waitForIdle()
            val idle = pixels()
            mainClock.autoAdvance = false
            val title = onNodeWithTag("catalog-card-${example.id}")
            val preview = onNodeWithTag("preview-${example.id}")
            title.performMouseInput { moveTo(center) }
            mainClock.advanceTimeBy(96)
            assertTrue(idle.contentEquals(pixels()), "${example.id}: title hover")
            preview.performMouseInput { moveTo(Offset(10f, 10f)) }
            for (delay in listOf(96L, 320L, 1056L)) {
                mainClock.advanceTimeBy(delay)
                assertTrue(idle.contentEquals(pixels()), "${example.id}: canvas hover")
            }
            preview.performMouseInput { click(Offset(10f, 10f)); exit() }
            mainClock.autoAdvance = true
        }
    }

    @Test
    fun onlyTheTitleNavigatesAndTheFieldKeepsItsInput() = runDesktopComposeUiTest(width = 320, height = 400) {
        val opened = mutableListOf<String>()
        val entry = GalleryCatalog.requireById("material-text-field")
        setContent {
            AuroraTheme(ThemeMode.AuroraDark) {
                ComponentCard(entry, { opened.add(entry.id) }, Modifier.width(296.dp))
            }
        }
        val field = onNode(hasSetTextAction())
        val title = onNodeWithTag("catalog-card-${entry.id}").assertTextEquals(entry.page.title.ru)
        val before = title.fetchSemanticsNode().boundsInRoot
        field.performMouseInput { click() }
        field.assertIsFocused().performTextInput("Aurora")
        field.performKeyInput { pressKey(Key.Tab) }
        title.assertIsFocused().performKeyInput { withKeyDown(Key.ShiftLeft) { pressKey(Key.Tab) } }
        field.assertIsFocused().assertTextContains("Aurora")
        assertEquals(before, title.fetchSemanticsNode().boundsInRoot)
        assertTrue(opened.isEmpty())
        title.performMouseInput { moveTo(center); press() }
        assertTrue(opened.isEmpty())
        title.performMouseInput { release(); exit() }
        assertEquals(listOf(entry.id), opened)
        title.performTouchInput { click() }
        assertEquals(List(2) { entry.id }, opened)
        title.requestFocus().performKeyInput { pressKey(Key.Enter) }
        assertEquals(List(3) { entry.id }, opened)
    }

    @Test
    fun compactCardWrapsTheLargerOfItsExampleAndTitle() = runDesktopComposeUiTest(width = 500, height = 500) {
        val entry = GalleryCatalog.requireById("tooltip")
        var spacing by mutableStateOf(AuroraSpacing())
        setContent {
            AuroraTheme(ThemeMode.AuroraLight, spacing = spacing) {
                ComponentCard(entry, {}, Modifier.width(449.dp))
            }
        }
        val tile = onNodeWithTag("catalog-tile-tooltip").fetchSemanticsNode().boundsInRoot
        val anchor = onNodeWithText("colors.primary").fetchSemanticsNode().boundsInRoot
        val preview = onNodeWithTag("preview-tooltip").fetchSemanticsNode().boundsInRoot
        val title = onNodeWithTag("catalog-card-tooltip").fetchSemanticsNode().boundsInRoot
        assertTrue(tile.width < 449f)
        assertEquals(anchor.height + 32f, preview.height)
        // The clickable text is inset on all sides so keyboard focus clears the frame.
        val inset = spacing.extraSmall.value
        assertEquals(1f, title.top - inset - preview.bottom)
        assertEquals(tile.bottom, title.bottom + inset)
        assertEquals(tile.left, title.left - inset)
        assertEquals(44f, title.height + 2 * inset)
        assertEquals(tile.center.x, anchor.center.x, 0.5f)
        runOnUiThread { spacing = spacing.copy(large = 24.dp) }
        val resized = onNodeWithTag("catalog-tile-tooltip").fetchSemanticsNode().boundsInRoot
        assertEquals(tile.height + 16f, resized.height)
    }

    @Test
    fun captionStaysVisibleWhileTheListExpandsAndCollapses() = runDesktopComposeUiTest(width = 320, height = 440) {
        val id = "animated-collapsing-items"
        setContent {
            AuroraTheme(ThemeMode.AuroraLight) {
                ComponentCard(GalleryCatalog.requireById(id), { fail("List opened its page") })
            }
        }
        val title = onNodeWithTag("catalog-card-$id")
        val tile = onNodeWithTag("catalog-tile-$id")
        val height = title.fetchSemanticsNode().boundsInRoot.height
        val inset = AuroraSpacing().extraSmall.value
        mainClock.autoAdvance = false
        repeat(2) {
            onNodeWithText(AuroraStrings.People.ru).performClick()
            repeat(25) {
                mainClock.advanceTimeByFrame()
                val caption = title.fetchSemanticsNode().boundsInRoot
                assertEquals(height, caption.height)
                assertEquals(tile.fetchSemanticsNode().boundsInRoot.bottom, caption.bottom + inset)
            }
        }
        mainClock.autoAdvance = true
    }

    @Test
    fun fieldOverviewTitlesOpenTheirOwnExamples() = runDesktopComposeUiTest(width = 320, height = 1600) {
        var opened: String? = null
        setContent {
            AuroraTheme(ThemeMode.AuroraLight) {
                TextFieldsShowcase(onOpenComponent = { opened = it })
            }
        }
        val fields = listOf("outlined", "filled", "floating", "underlined", "search", "prefix", "password", "tags")
        for ((index, name) in fields.withIndex()) {
            val heading = hasAnyAncestor(SemanticsMatcher.keyIsDefined(SemanticsProperties.Heading)) and
                hasAnyAncestor(hasTestTag("field-example-$index"))
            onNode(hasClickAction() and heading).performClick()
            assertEquals("$name-text-field", opened)
        }
    }

    @Test
    fun tokenAndTitleHaveSeparateDestinations() = runDesktopComposeUiTest(width = 1280, height = 900) {
        setContent { TestGallery() }
        fun showGrid() {
            onNodeWithTag("section-Components").onChildAt(0).performScrollTo().performClick()
            onNodeWithTag("catalog-Components").performScrollToNode(hasTestTag("catalog-card-tooltip"))
        }
        showGrid()
        onNodeWithText("colors.primary").performMouseInput { click() }
        onNodeWithTag("token-colors.primary").assertIsDisplayed().assertIsFocused()
        showGrid()
        onNodeWithTag("catalog-card-tooltip").performMouseInput { click() }
        onNodeWithTag("toolbar-title").assertTextEquals(GalleryCatalog.requireById("tooltip").toolbarTitle.en)
    }

    @Test
    fun previewsRespondToRealInputWithoutOpeningPages() = runDesktopComposeUiTest(width = 320, height = 720) {
        var id by mutableStateOf("button")
        setContent {
            AuroraTheme(ThemeMode.AuroraLight) {
                key(id) {
                    ComponentCard(GalleryCatalog.requireById(id), { fail("Preview opened $id") }, Modifier.width(288.dp))
                }
            }
        }
        fun preview() = onNodeWithTag("preview-$id")
        val button = onNode(hasClickAction() and hasAnyAncestor(hasTestTag("preview-button")))
        val size = button.fetchSemanticsNode().size
        button.performTouchInput { click() }
        button.assertTextEquals(AuroraStrings.Done.ru)
        assertEquals(size, button.fetchSemanticsNode().size)
        button.performMouseInput { moveTo(center); click(); exit() }
        button.assertTextEquals(AuroraStrings.Button.ru)
        runOnUiThread { id = "animated-collapsing-items" }
        preview().performMouseInput { moveTo(center); click(); exit() }
        onNodeWithText(AuroraStrings.RecentActivity.ru).performTouchInput { click() }
        onNodeWithText(AuroraStrings.RecentActivity.ru).assertIsSelected()
        runOnUiThread { id = "card" }
        preview().performTouchInput { click() }
        onNodeWithText(AuroraStrings.Collapse.ru, useUnmergedTree = true).assertIsDisplayed()
        runOnUiThread { id = "dropdown-menu" }
        onNodeWithTag("menu-trigger").performMouseInput { click() }
        onNodeWithText(AuroraStrings.Profile.ru).assertIsDisplayed().performClick()
        onNodeWithText(AuroraStrings.Profile.ru).assertDoesNotExist()
        runOnUiThread { id = "tooltip" }
        val anchor = onNodeWithText("colors.primary")
        val hint = onNodeWithTag("token-swatch")
        hint.assertDoesNotExist()
        anchor.performMouseInput { moveTo(center) }
        hint.assertIsDisplayed()
        mainClock.advanceTimeBy(1600)
        hint.assertIsDisplayed()
        anchor.performMouseInput { exit() }
        hint.assertDoesNotExist()
    }
}
