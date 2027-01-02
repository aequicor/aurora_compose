@file:OptIn(androidx.compose.ui.test.ExperimentalTestApi::class)

package ru.aequicor

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.asSkiaBitmap
import androidx.compose.ui.graphics.toPixelMap
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.*
import androidx.compose.ui.test.v2.runDesktopComposeUiTest
import androidx.compose.ui.unit.dp
import org.jetbrains.skia.EncodedImageFormat
import org.jetbrains.skia.Image
import ru.aequicor.uikit.components.AuroraButton
import ru.aequicor.uikit.components.text_fields.outlined.AuroraOutlinedTextField
import ru.aequicor.uikit.gallery.demos.IconsDemo
import ru.aequicor.uikit.components.dropdown.*
import ru.aequicor.uikit.theme.Aurora
import ru.aequicor.uikit.theme.AuroraTheme
import ru.aequicor.uikit.theme.ThemeMode
import java.io.File
import kotlin.test.*

private fun DesktopComposeUiTest.snapshot(name: String) {
    val png = Image.makeFromBitmap(captureToImage().asSkiaBitmap()).encodeToData(EncodedImageFormat.PNG)!!
    File("build/visual-check").apply { mkdirs() }.resolve("focus-$name.png").writeBytes(png.bytes)
}

class FocusPolicyTest {
    @Test
    fun pointerPressAndSelectionDoNotOutlineIcon() {
        for (theme in ThemeMode.entries) runDesktopComposeUiTest(width = 490, height = 400) {
            setContent {
                AuroraTheme(theme) {
                    Box(Modifier.fillMaxSize().background(Aurora.colors.background)) { IconsDemo() }
                }
            }
            val tile = onNodeWithText("Add")
            fun checkSurface(step: String) {
                mainClock.advanceTimeBy(300)
                val pixels = tile.captureToImage().toPixelMap()
                val y = pixels.height / 2
                snapshot("icon-$theme-$step")
                for (x in listOf(0, 1, pixels.width - 1, pixels.width - 2)) {
                    assertEquals(pixels[8, y], pixels[x, y], "$theme $step left/right edge $x")
                }
            }
            tile.performMouseInput { moveTo(center); press() }
            checkSurface("down")
            tile.performMouseInput { release(); exit() }
            tile.assertIsSelected()
            checkSurface("selected")
            onNodeWithText("Aurora").performTouchInput { click() }
            tile.performTouchInput { click() }
            checkSurface("touch")
        }
    }

    @Test
    fun textEditingKeepsInitialOutlineAcrossKeyboardNavigation() = runDesktopComposeUiTest(width = 380, height = 300) {
        setContent {
            AuroraTheme(ThemeMode.AuroraLight) {
                Column(Modifier.fillMaxSize().background(Aurora.colors.background).padding(20.dp),
                    verticalArrangement = Arrangement.spacedBy(16.dp)) {
                    AuroraButton("Start", {})
                    AuroraOutlinedTextField("", {}, "Title")
                    AuroraButton("End", {}, Modifier.testTag("end"))
                }
            }
        }
        val field = onNode(hasSetTextAction())
        fun edge() = field.captureToImage().toPixelMap().let { it[1, it.height / 2] }
        val initial = edge()
        field.performMouseInput { click(center) }
        field.assertIsFocused()
        snapshot("field-click")
        assertEquals(initial, edge(), "Pointer focus thickened the field border")
        field.performKeyInput { pressKey(Key.A) }
        assertEquals(initial, edge(), "Typing is not navigation")
        field.performKeyInput { pressKey(Key.Tab) }
        val next = onNodeWithTag("end").assertIsFocused()
        val keyboardButton = next.captureToImage().toPixelMap()
        next.performKeyInput { withKeyDown(Key.ShiftLeft) { pressKey(Key.Tab) } }
        field.assertIsFocused()
        assertEquals(initial, edge(), "Shift+Tab must preserve the resting field border")
        snapshot("field-keyboard")
        field.performMouseInput { click(center) }
        field.assertIsFocused()
        assertEquals(initial, edge(), "Clicking an already focused field must preserve the border")
        next.performMouseInput { click(center) }
        mainClock.advanceTimeBy(500)
        val clicked = next.captureToImage().toPixelMap()
        assertNotEquals(keyboardButton[1, keyboardButton.height / 2], clicked[1, clicked.height / 2])
        assertEquals(clicked[8, clicked.height / 2], clicked[1, clicked.height / 2])
    }

    @Test
    fun menuRestoresFocusWithoutPointerRing() = runDesktopComposeUiTest(width = 400, height = 260) {
        setContent {
            AuroraTheme(ThemeMode.AuroraLight) {
                Box(Modifier.fillMaxSize().background(Aurora.colors.background).padding(30.dp)) {
                    AuroraDropdownMenu {
                        AuroraDropdownMenuTrigger("Menu")
                        AuroraDropdownMenuContent { AuroraDropdownMenuItem("Select", onClick = {}) }
                    }
                }
            }
        }
        val menu = onNodeWithText("Menu")
        fun outerEdge() = menu.fetchSemanticsNode().boundsInRoot.let { rect ->
            captureToImage().toPixelMap()[rect.center.x.toInt(), rect.top.toInt() - 1]
        }
        val idle = outerEdge()
        snapshot("menu-idle")
        menu.performMouseInput { click() }
        onNodeWithText("Select").performMouseInput { click() }
        menu.assertIsFocused()
        snapshot("menu-pointer")
        assertEquals(idle, outerEdge())
        menu.performKeyInput { pressKey(Key.Enter) }
        onNodeWithText("Select").performKeyInput { pressKey(Key.Escape) }
        menu.assertIsFocused()
        snapshot("menu-pointer-escape")
        assertEquals(idle, outerEdge(), "Escape must preserve the pointer focus appearance")
        menu.performKeyInput { pressKey(Key.Tab) }
        menu.assertIsFocused()
        menu.performKeyInput { pressKey(Key.Enter) }
        onNodeWithText("Select").performKeyInput { pressKey(Key.Escape) }
        menu.assertIsFocused()
        snapshot("menu-keyboard")
        assertEquals(idle, outerEdge(), "Escape must also hide the keyboard focus ring")
        menu.performKeyInput { pressKey(Key.Tab) }
        menu.assertIsFocused()
        assertNotEquals(idle, outerEdge())
    }

    @Test
    fun designRuleIsDiscoverableAndInteractive() = runDesktopComposeUiTest(width = 1220, height = 880) {
        setContent { TestGallery() }
        onNodeWithText("Design System").performScrollTo().assertIsDisplayed().performClick()
        onNodeWithTag("catalog-card-focus").performScrollTo().performClick()
        val sidebar = hasAnyAncestor(hasTestTag("section-Components"))
        onNode(hasText("Select") and hasClickAction() and !sidebar).performMouseInput { click() }
        onNodeWithText("Selected").assertIsDisplayed()
        onNodeWithText("Name").assertExists()
        snapshot("design-rule")
    }
}
