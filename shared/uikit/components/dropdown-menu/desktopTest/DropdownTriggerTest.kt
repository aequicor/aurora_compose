@file:OptIn(androidx.compose.ui.test.ExperimentalTestApi::class)

package ru.aequicor

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asSkiaBitmap
import androidx.compose.ui.graphics.toPixelMap
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.test.*
import androidx.compose.ui.test.v2.runDesktopComposeUiTest
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.unit.dp
import org.jetbrains.skia.Image
import ru.aequicor.uikit.components.dropdown.*
import ru.aequicor.uikit.gallery.GalleryCatalog
import ru.aequicor.uikit.gallery.WorkbenchScreen
import ru.aequicor.uikit.theme.Aurora
import ru.aequicor.uikit.theme.AuroraTheme
import ru.aequicor.uikit.theme.ThemeMode
import ru.aequicor.uikit.tokens.AuroraFocus
import java.io.File
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotEquals

class DropdownTriggerTest {
    @Test
    fun compactPreviewRetainsBorderlessStyleAfterSelection() = runDesktopComposeUiTest(width = 320, height = 840) {
        setContent {
            AuroraTheme(ThemeMode.AuroraDark) {
                Box(Modifier.fillMaxSize().background(Aurora.colors.background)) {
                    WorkbenchScreen(GalleryCatalog.requireById("dropdown-menu"), {}, compact = true)
                }
            }
        }
        fun save(name: String) {
            val png = Image.makeFromBitmap(captureToImage().asSkiaBitmap()).encodeToData()!!
            File("build/visual-check").apply { mkdirs() }.resolve("borderless-$name.png").writeBytes(png.bytes)
        }

        val selector = onNodeWithTag("preview-state")
        val selectorBounds = selector.fetchSemanticsNode().boundsInRoot
        val previewTop = onNodeWithTag("live-preview").fetchSemanticsNode().boundsInRoot.top
        val initial = selector.captureToImage().toPixelMap()
        fun checkStableSelector() {
            assertEquals(selectorBounds, selector.fetchSemanticsNode().boundsInRoot)
            assertEquals(previewTop, onNodeWithTag("live-preview").fetchSemanticsNode().boundsInRoot.top)
            // The trailing 24 px contain just the chevron and its inset at density 1.
            val pixels = selector.captureToImage().toPixelMap()
            for (x in pixels.width - 24 until pixels.width) for (y in 0 until pixels.height) {
                assertEquals(initial[x, y], pixels[x, y], "Chevron changed at ($x, $y)")
            }
        }
        selector.performTouchInput { click() }
        onNodeWithText("Без рамки").performTouchInput { click() }
        checkStableSelector()
        val button = onNodeWithTag("menu-trigger").assertTextEquals("Параметры")
        val closedBounds = button.fetchSemanticsNode().boundsInRoot
        save("compact")
        button.performTouchInput { click() }
        assertEquals(closedBounds, button.fetchSemanticsNode().boundsInRoot)
        save("open")
        selector.assertTextEquals("Открыто без рамки")
        checkStableSelector()
        val layouts = mutableListOf<TextLayoutResult>()
        onNodeWithText("Открыто без рамки", useUnmergedTree = true)
            .performSemanticsAction(SemanticsActions.GetTextLayoutResult) { check(it(layouts)) }
        assertEquals(false, layouts.single().isLineEllipsized(0))
        onNode(hasText("Профиль") and hasAnyAncestor(isPopup())).performTouchInput { click() }
        selector.assertTextEquals("Без рамки")
        checkStableSelector()
        val pixels = button.captureToImage().toPixelMap()
        assertEquals(pixels[pixels.width / 2, 5], pixels[pixels.width / 2, 0])

        onNodeWithTag("storyboard-expand").performClick()
        fun seek(ms: Float) {
            onNodeWithTag("motion-curve").performSemanticsAction(SemanticsActions.SetProgress) { check(it(ms)) }
        }
        val stage = onNodeWithTag("live-preview")
        val stageSize = stage.fetchSemanticsNode().size
        seek(80f)
        assertEquals(stageSize, stage.fetchSemanticsNode().size)
        selector.assertTextEquals("Открыто без рамки")
        save("animation")
        seek(0f)
        assertEquals(stageSize, stage.fetchSemanticsNode().size)
        selector.assertTextEquals("Без рамки")
        onNode(hasText("Профиль") and hasAnyAncestor(isPopup())).assertDoesNotExist()
    }

    @Test
    fun borderlessKeepsFillSizeAndKeyboardFocus() {
        for (theme in ThemeMode.entries) runDesktopComposeUiTest(width = 320, height = 420) {
            var fill = Color.Unspecified
            var border = Color.Unspecified
            val backdrop = Color.Gray
            setContent {
                AuroraTheme(theme, focus = AuroraFocus(ringWidth = 4.dp)) {
                    fill = Aurora.colors.surfaceContainer
                    border = Aurora.colors.border
                    Column(Modifier.fillMaxSize().background(backdrop).padding(24.dp),
                        verticalArrangement = Arrangement.spacedBy(16.dp)) {
                        AuroraDropdownMenu {
                            AuroraDropdownMenuTrigger("Options", outlined = false)
                            AuroraDropdownMenuContent { AuroraDropdownMenuItem("Select", {}) }
                        }
                        AuroraDropdownMenu { AuroraDropdownMenuTrigger("Next") }
                        AuroraDropdownMenu { AuroraDropdownMenuTrigger("Disabled", disabled = true, outlined = false) }
                    }
                }
            }
            val button = onNodeWithText("Options")
            val next = onNodeWithText("Next")
            val bounds = button.fetchSemanticsNode().boundsInRoot
            fun edge(y: Int) = captureToImage().toPixelMap()[bounds.center.x.toInt(), bounds.top.toInt() + y]
            fun checkBorderless() {
                mainClock.advanceTimeBy(350)
                assertEquals(edge(5), edge(0), "Unexpected border in $theme")
                assertEquals(backdrop, edge(-1), "Unexpected pointer focus in $theme")
                assertEquals(bounds, button.fetchSemanticsNode().boundsInRoot)
            }

            val original = next.captureToImage().toPixelMap()
            assertEquals(border, original[original.width / 2, 0])
            assertEquals(fill, original[original.width / 2, 5])
            assertEquals(original.height, bounds.height.toInt())
            assertEquals(fill, edge(0))
            assertNotEquals(backdrop, fill)
            onNodeWithText("Disabled").assertIsNotEnabled()
            button.performMouseInput { moveTo(center); press() }
            checkBorderless()
            button.performMouseInput { release(); exit() }
            onNodeWithText("Select").assertIsDisplayed()
            checkBorderless()
            onNodeWithText("Select").performMouseInput { click() }
            button.assertIsFocused()
            checkBorderless()
            button.performKeyInput { pressKey(Key.Tab) }
            next.assertIsFocused().performKeyInput { withKeyDown(Key.ShiftLeft) { pressKey(Key.Tab) } }
            button.assertIsFocused()
            assertNotEquals(backdrop, edge(-3))
            assertEquals(backdrop, edge(-5))
            button.performKeyInput { pressKey(Key.Spacebar) }
            onNodeWithText("Select").performKeyInput { pressKey(Key.Escape) }
            button.assertIsFocused()
            button.performTouchInput { click() }
            onNodeWithText("Select").assertIsDisplayed()
            checkBorderless()
            onNodeWithText("Select").performTouchInput { click() }
            checkBorderless()
        }
    }
}
