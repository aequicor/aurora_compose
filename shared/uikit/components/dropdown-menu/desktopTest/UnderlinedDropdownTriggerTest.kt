@file:OptIn(androidx.compose.ui.test.ExperimentalTestApi::class)

package ru.aequicor

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asSkiaBitmap
import androidx.compose.ui.graphics.toPixelMap
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.test.*
import androidx.compose.ui.test.v2.runDesktopComposeUiTest
import androidx.compose.ui.unit.dp
import org.jetbrains.skia.Image
import ru.aequicor.uikit.components.dropdown.*
import ru.aequicor.uikit.gallery.GalleryCatalog
import ru.aequicor.uikit.gallery.GallerySection
import ru.aequicor.uikit.gallery.WorkbenchScreen
import ru.aequicor.uikit.theme.Aurora
import ru.aequicor.uikit.theme.AuroraTheme
import ru.aequicor.uikit.theme.ThemeMode
import ru.aequicor.uikit.tokens.AuroraFocus
import ru.aequicor.uikit.tokens.AuroraSpacing
import java.io.File
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class UnderlinedDropdownTriggerTest {
    // At density 1 the last row must be a continuous 1 dp stroke, including both corners.
    private fun SemanticsNodeInteraction.checkEdges(line: Color, surface: Color) {
        val pixels = captureToImage().toPixelMap()
        val last = pixels.height - 1
        assertTrue((0 until pixels.width).all { pixels[it, last] == line }, "Incomplete underline")
        assertTrue((0 until pixels.width).all { pixels[it, last - 1] == surface }, "Thick underline")
        assertEquals(surface, pixels[pixels.width / 2, 0])
        assertEquals(surface, pixels[0, last / 2])
        assertEquals(surface, pixels[pixels.width - 1, last / 2])
    }

    @Test
    fun everyComponentPreviewUsesUnderlinedStateSelector() {
        for (width in listOf(320, 1280)) runDesktopComposeUiTest(width = width, height = 900) {
            val pages = GalleryCatalog.bySection(GallerySection.Components)
            var current by mutableStateOf(pages.first())
            var theme by mutableStateOf(ThemeMode.AuroraLight)
            var line = Color.Unspecified
            var surface = Color.Unspecified
            setContent {
                AuroraTheme(theme) {
                    line = Aurora.colors.borderStrong
                    surface = Aurora.colors.background
                    Box(Modifier.fillMaxSize().background(surface)) {
                        key(current.id) { WorkbenchScreen(current, {}, compact = width == 320) }
                    }
                }
            }
            for (mode in ThemeMode.entries) for (page in pages) {
                runOnUiThread { theme = mode; current = page }
                val selector = onNodeWithTag("preview-state").assertIsDisplayed()
                selector.assertWidthIsEqualTo(176.dp)
                selector.checkEdges(line, surface)
            }
        }
    }

    @Test
    fun underlineSurvivesPressSelectionAndKeyboardNavigation() {
        for (theme in ThemeMode.entries) runDesktopComposeUiTest(width = 320, height = 400) {
            var line = Color.Unspecified
            var hover = Color.Unspecified
            val backdrop = Color.Gray
            setContent {
                AuroraTheme(theme, focus = AuroraFocus(ringWidth = 4.dp), spacing = AuroraSpacing(small = 12.dp)) {
                    line = Aurora.colors.borderStrong
                    hover = Aurora.colors.navigationHover
                    Column(Modifier.fillMaxSize().background(backdrop).padding(20.dp)) {
                        AuroraDropdownMenu {
                            AuroraDropdownMenuTrigger("Options", style = AuroraDropdownMenuTriggerStyle.Underlined)
                            // Keep the popup shadow clear of the pixels sampled on the trigger.
                            AuroraDropdownMenuContent(sideOffset = 40.dp) { AuroraDropdownMenuItem("Select", {}) }
                        }
                        AuroraDropdownMenu { AuroraDropdownMenuTrigger("Next") }
                    }
                }
            }
            val trigger = onNodeWithText("Options")
            val option = onNodeWithText("Select")
            val bounds = trigger.fetchSemanticsNode().boundsInRoot
            val label = onNodeWithText("Options", useUnmergedTree = true).fetchSemanticsNode().boundsInRoot
            assertEquals(12f, label.left - bounds.left)
            fun outerEdge() = captureToImage().toPixelMap()[bounds.center.x.toInt(), bounds.top.toInt() - 3]
            trigger.checkEdges(line, backdrop)
            trigger.performMouseInput { moveTo(center); press() }
            mainClock.advanceTimeBy(300)
            trigger.checkEdges(line, hover)
            assertEquals(backdrop, outerEdge())
            trigger.performMouseInput { release(); exit() }
            option.assertIsDisplayed()
            trigger.checkEdges(line, backdrop)
            option.performMouseInput { click() }
            trigger.assertIsFocused()
            assertEquals(backdrop, outerEdge())
            trigger.performKeyInput { pressKey(Key.Tab) }
            onNodeWithText("Next").assertIsFocused().performKeyInput { withKeyDown(Key.ShiftLeft) { pressKey(Key.Tab) } }
            trigger.assertIsFocused()
            assertEquals(line, outerEdge())
            trigger.performKeyInput { pressKey(Key.Enter) }
            option.performKeyInput { pressKey(Key.Escape) }
            trigger.assertIsFocused()
            trigger.performTouchInput { click() }
            option.performTouchInput { click() }
            trigger.checkEdges(line, backdrop)
            assertEquals(backdrop, outerEdge())
            assertEquals(bounds, trigger.fetchSemanticsNode().boundsInRoot)
        }
    }

    @Test
    fun underlinedDemoKeepsItsStyleWhenOpenedAndClosed() = runDesktopComposeUiTest(width = 1280, height = 900) {
        setContent { TestGallery() }
        onNodeWithContentDescription("Light theme").performClick()
        onNodeWithText("Components").performClick()
        onAllNodesWithText("Dropdown Menu").onFirst().performScrollTo().performClick()
        val selector = onNodeWithTag("preview-state")
        val initialBounds = selector.fetchSemanticsNode().boundsInRoot
        selector.performClick()
        onNode(hasText("Underlined") and hasAnyAncestor(isPopup())).performClick()
        assertEquals(initialBounds, selector.fetchSemanticsNode().boundsInRoot)
        val button = onNodeWithTag("menu-trigger").assertTextEquals("Options")
        button.performMouseInput { moveTo(center); click(); exit() }
        selector.assertTextEquals("Open underlined")
        assertEquals(initialBounds, selector.fetchSemanticsNode().boundsInRoot)
        val png = Image.makeFromBitmap(captureToImage().asSkiaBitmap()).encodeToData()!!
        File("build/visual-check").apply { mkdirs() }.resolve("underlined-open.png").writeBytes(png.bytes)
        onNode(hasText("Profile") and hasAnyAncestor(isPopup())).performClick()
        selector.assertTextEquals("Underlined")
        assertEquals(initialBounds, selector.fetchSemanticsNode().boundsInRoot)
        val pixels = button.captureToImage().toPixelMap()
        val underline = pixels[0, pixels.height - 1]
        assertTrue(underline != pixels[0, 0])
        button.checkEdges(underline, pixels[0, 0])
    }
}
