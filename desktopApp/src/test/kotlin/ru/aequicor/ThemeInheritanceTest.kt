@file:OptIn(androidx.compose.ui.test.ExperimentalTestApi::class)

package ru.aequicor

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.selection.selectable
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.toPixelMap
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.*
import androidx.compose.ui.test.v2.runDesktopComposeUiTest
import androidx.compose.ui.unit.dp
import ru.aequicor.uikit.components.*
import ru.aequicor.uikit.components.text_fields.material_classic.AuroraMaterialTextField
import ru.aequicor.uikit.components.text_fields.outlined.AuroraOutlinedTextField
import ru.aequicor.uikit.components.text_fields.plain.AuroraPlainTextField
import ru.aequicor.uikit.theme.*
import ru.aequicor.uikit.tokens.*
import kotlin.test.*
import kotlin.time.Duration.Companion.milliseconds

class ThemeInheritanceTest {
    @Test
    fun foundationActionsAndAuroraUseTheSameKeyboardPolicy() = runDesktopComposeUiTest(width = 320, height = 400) {
        val colors = auroraLightColors()
        var width by mutableStateOf(4.dp)
        setContent {
            AuroraTheme(ThemeMode.AuroraLight, focus = AuroraFocus(ringWidth = width)) {
                Column(Modifier.fillMaxSize().background(Aurora.colors.background).padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    AuroraButton("Start", {})
                    Box(Modifier.size(120.dp, 40.dp).testTag("plain").clickable {})
                    Box(Modifier.size(120.dp, 40.dp).testTag("select").selectable(false) {})
                    AuroraCard(Modifier.width(120.dp).testTag("card"), onClick = {}) { Spacer(Modifier.height(20.dp)) }
                }
            }
        }
        fun ring(tag: String, expected: Int) {
            val tile = onNodeWithTag(tag).assertIsFocused()
            val pixels = tile.captureToImage().toPixelMap()
            val actual = (0..6).count { pixels[it, pixels.height / 2] == colors.primary }
            assertEquals(expected, actual, tag)
        }
        onNodeWithText("Start").requestFocus()
        onRoot().performKeyInput { pressKey(Key.Tab) }
        ring("plain", 4)
        runOnUiThread { width = 2.dp }
        ring("plain", 2)
        val first = onNodeWithTag("plain")
        first.performMouseInput { moveTo(center); press() }
        val pressed = first.captureToImage().toPixelMap()
        assertEquals(colors.background, pressed[1, 20])
        assertEquals(colors.background, pressed[30, 20])
        first.performMouseInput { release() }
        first.requestFocus()
        first.performKeyInput { pressKey(Key.Tab) }
        ring("select", 2)
        onRoot().performKeyInput { pressKey(Key.Tab) }
        ring("card", 2)
    }

    @Test
    fun nestedThemeAndFieldOverridesStayScoped() = runDesktopComposeUiTest(width = 420, height = 520) {
        val settings = AuroraFocus(fieldFocus = FieldFocus.ClickFill, outlinedBorder = FieldBorder.None)
        val spacing = AuroraSpacing(medium = 18.dp)
        val motion = AuroraMotion(fast = 180.milliseconds)
        val shapes = AuroraShapes()
        setContent {
            AuroraTheme(ThemeMode.AuroraLight, focus = settings, motion = motion, shapes = shapes, spacing = spacing) {
                Column(Modifier.fillMaxSize().background(Aurora.colors.background).padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    AuroraOutlinedTextField("A", {}, "First")
                    AuroraTheme(ThemeMode.AuroraDark) {
                        assertEquals(settings, Aurora.focus)
                        assertEquals(motion, Aurora.motion)
                        assertEquals(spacing, Aurora.spacing)
                        assertEquals(shapes, Aurora.shapes)
                        AuroraMaterialTextField("B", {}, "Nested")
                    }
                    AuroraPlainTextField("C", {}, "Override", focusIndicator = FieldFocus.CaretOnly)
                    AuroraPlainTextField("D", {}, "Last")
                }
            }
        }
        val fields = onAllNodes(hasSetTextAction())
        fun fill(i: Int) = fields[i].captureToImage().toPixelMap().let { it[it.width - 12, it.height / 2] }
        val light = auroraLightColors()
        val dark = auroraDarkColors()
        for (i in 0..3) {
            fields[i].performMouseInput { click() }
            fields[i].assertIsFocused()
            val expected = when (i) {
                1 -> dark.navigationSelected
                2 -> light.background
                else -> light.navigationSelected
            }
            assertEquals(expected, fill(i), "Field $i")
        }
        for (i in 2 downTo 0) {
            onRoot().performKeyInput { withKeyDown(Key.ShiftLeft) { pressKey(Key.Tab) } }
            fields[i].assertIsFocused()
            assertEquals(if (i == 1) dark.surfaceInset else light.background, fill(i))
        }
        val pixels = fields[0].captureToImage().toPixelMap()
        assertEquals(light.background, pixels[0, pixels.height / 2])
    }
}
