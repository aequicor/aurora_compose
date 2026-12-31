@file:OptIn(androidx.compose.ui.test.ExperimentalTestApi::class)

package ru.aequicor

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.graphics.toPixelMap
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.state.ToggleableState
import androidx.compose.ui.test.*
import androidx.compose.ui.test.v2.runDesktopComposeUiTest
import androidx.compose.ui.unit.dp
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotEquals
import ru.aequicor.uikit.components.selection.AuroraCheckbox
import ru.aequicor.uikit.theme.*
import ru.aequicor.uikit.tokens.AuroraShapes
import ru.aequicor.uikit.tokens.AuroraSpacing

class AuroraCheckboxTest {
    @Test
    fun hoverOverLabelChangesOnlyTheMarkAndRestoresItsFill() = runDesktopComposeUiTest(320, 180) {
        var mode by mutableStateOf(ThemeMode.AuroraLight)
        var enabled by mutableStateOf(true)
        var checked by mutableStateOf(false)
        setContent {
            CompositionLocalProvider(LocalAuroraPreferences provides AuroraPreferences(reduceMotion = true)) {
                AuroraTheme(mode) {
                    Box(Modifier.fillMaxSize()) {
                        AuroraCheckbox("Option", checked, {}, Modifier.width(240.dp), enabled = enabled)
                    }
                }
            }
        }
        val row = onNodeWithText("Option")
        val mark = onNodeWithTag("aurora-checkbox-mark", useUnmergedTree = true)
        fun fill() = mark.captureToImage().toPixelMap().let { it[it.width / 2, it.height / 4] }
        val frame = row.fetchSemanticsNode().boundsInRoot
        for (theme in ThemeMode.entries) {
            runOnIdle { mode = theme }
            for (selected in listOf(false, true)) {
                runOnIdle { checked = selected; enabled = true }
                onRoot().performMouseInput { moveTo(bottomRight) }
                val idle = fill()
                row.performMouseInput { moveTo(center) }
                val hover = fill()
                assertNotEquals(idle, hover)
                row.performMouseInput { press() }
                assertNotEquals(hover, fill())
                row.performMouseInput { release(); exit() }
                assertEquals(idle, fill())
                assertEquals(frame, row.fetchSemanticsNode().boundsInRoot)
                runOnIdle { enabled = false }
                val locked = fill()
                row.performMouseInput { moveTo(center) }
                assertEquals(locked, fill())
                row.performMouseInput { exit() }
            }
        }
    }

    @Test
    fun mixedAlwaysRequestsOnAndWaitsForTheOwner() = runDesktopComposeUiTest(340, 140) {
        val changes = mutableListOf<Boolean>()
        var checked by mutableStateOf(false)
        var mixed by mutableStateOf(true)
        setContent {
            AuroraTheme(ThemeMode.AuroraLight) {
                AuroraCheckbox("All files", checked, { changes += it }, indeterminate = mixed)
            }
        }
        val row = onNodeWithText("All files")
        val partial = SemanticsMatcher.expectValue(SemanticsProperties.ToggleableState, ToggleableState.Indeterminate)
        row.assert(SemanticsMatcher.expectValue(SemanticsProperties.Role, Role.Checkbox)).assert(partial)
        val bounds = row.fetchSemanticsNode().boundsInRoot
        row.performMouseInput { click(centerRight - androidx.compose.ui.geometry.Offset(6f, 0f)) }
        row.assert(partial)
        runOnIdle { checked = true }
        row.assert(partial).performTouchInput { click(centerLeft + androidx.compose.ui.geometry.Offset(9f, 0f)) }
        row.assert(partial)
        runOnIdle { mixed = false }
        row.assertIsOn().performClick()
        row.assertIsOn()
        runOnIdle { checked = false }
        row.assertIsOff().performClick()
        assertEquals(listOf(true, true, false, true), changes)
        assertEquals(bounds, row.fetchSemanticsNode().boundsInRoot)
    }

    @Test
    fun tabSkipsDisabledRowAndKeyboardActivationFiresOnce() = runDesktopComposeUiTest(320, 220) {
        var checked by mutableStateOf(false)
        val events = mutableListOf<Boolean>()
        setContent {
            AuroraTheme(ThemeMode.AuroraDark) {
                Column {
                    AuroraCheckbox("Images", false, {})
                    AuroraCheckbox("Locked", true, { error("Disabled callback") }, enabled = false)
                    AuroraCheckbox("Documents", checked, { checked = it; events += it })
                }
            }
        }
        val first = onNodeWithText("Images")
        val last = onNodeWithText("Documents")
        onNodeWithText("Locked").assertIsNotEnabled().assertIsOn().performMouseInput { click(center) }
        first.requestFocus().performKeyInput { pressKey(Key.Tab) }
        last.assertIsFocused().performKeyInput { pressKey(Key.Spacebar) }
        last.assertIsOn().performKeyInput { pressKey(Key.Enter) }
        last.assertIsOff().performKeyInput { withKeyDown(Key.ShiftLeft) { pressKey(Key.Tab) } }
        first.assertIsFocused()
        assertEquals(listOf(true, false), events)
    }

    @Test
    fun themeControlsShapeSpacingAndTouchHeightWithoutPerRowOverrides() = runDesktopComposeUiTest(380, 320) {
        var mode by mutableStateOf(ThemeMode.AuroraLight)
        var touch by mutableStateOf(false)
        var expectedInk = 0
        setContent {
            CompositionLocalProvider(
                LocalAuroraPreferences provides AuroraPreferences(
                    touchLayout = touch, textScale = if (touch) 1.2f else 1f, reduceMotion = true,
                ),
            ) {
                AuroraTheme(
                    themeMode = mode,
                    shapes = AuroraShapes(small = RectangleShape),
                    spacing = AuroraSpacing(small = if (touch) 16.dp else 8.dp),
                ) {
                    val ink = Aurora.colors.primary.toArgb()
                    SideEffect { expectedInk = ink }
                    Column(Modifier.background(Aurora.colors.background)) {
                        AuroraCheckbox("Files", true, {}, Modifier.testTag("auto"))
                        AuroraCheckbox("Manual", true, {}, targetSize = 40.dp)
                        AuroraCheckbox("Images", false, {})
                    }
                }
            }
        }
        val row = onNodeWithTag("auto")
        fun left() = onNodeWithText("Files", useUnmergedTree = true).fetchSemanticsNode().boundsInRoot.left
        fun corner(): Int {
            val pixels = row.captureToImage().toPixelMap()
            return pixels[1, pixels.height / 2 - 8].toArgb()
        }
        row.assertHeightIsEqualTo(32.dp)
        onNodeWithText("Manual").assertHeightIsEqualTo(40.dp)
        val initialLeft = left()
        val light = corner()
        assertEquals(expectedInk, light)
        runOnIdle {
            mode = ThemeMode.AuroraDark
            touch = true
        }
        row.assertHeightIsAtLeast(48.dp)
        onNodeWithText("Images").assertHeightIsAtLeast(48.dp)
        assertEquals(8f, left() - initialLeft)
        assertEquals(expectedInk, corner())
        assertNotEquals(light, corner())
        // A press tints the entire square even with reduced motion. The outermost
        // painted pixel must still match the fill inside the mark, with no shrink.
        row.performMouseInput { moveTo(center); press() }
        val pressed = row.captureToImage().toPixelMap()
        val top = pressed.height / 2 - 9
        assertNotEquals(expectedInk, pressed[4, top + 3].toArgb())
        assertEquals(pressed[4, top + 3], pressed[0, top], "Reduced motion keeps the mark at full size")
        row.performMouseInput { release(); exit() }
        assertEquals(expectedInk, corner())
    }

    @Test
    fun pointerLeavesRowEdgeUntouchedWhileTabShowsKeyboardFocus() = runDesktopComposeUiTest(360, 190) {
        var mode by mutableStateOf(ThemeMode.AuroraLight)
        var checked by mutableStateOf(false)
        setContent {
            AuroraTheme(mode) {
                Column(Modifier.background(Aurora.colors.background)) {
                    AuroraCheckbox("First", false, {})
                    AuroraCheckbox("Option", checked, { checked = it }, Modifier.width(240.dp))
                }
            }
        }
        val row = onNodeWithText("Option")
        fun edge(): Int {
            val pixels = row.captureToImage().toPixelMap()
            return pixels[pixels.width / 2, 0].toArgb()
        }
        for (theme in ThemeMode.entries) {
            runOnIdle { mode = theme }
            onNodeWithText("First").requestFocus()
            val resting = edge()
            row.performMouseInput { moveTo(center); press() }
            assertEquals(resting, edge())
            row.performMouseInput { release() }
            row.assertIsOn()
            assertEquals(resting, edge())
            row.performMouseInput { exit() }
            row.performTouchInput { click(center) }
            row.assertIsOff()
            assertEquals(resting, edge())
            onNodeWithText("First").requestFocus().performKeyInput { pressKey(Key.Tab) }
            row.assertIsFocused()
            assertNotEquals(resting, edge())
        }
    }
}
